#!/usr/bin/env python3
"""Lê e altera pom.xml sem reformatar o arquivo. Só grava quando todas as alterações deram certo.

  pom.py info <pom>                              groupId, artifactId, versão e se tem <modules>
  pom.py modular <raiz> <runner> <modulo>        registra um módulo de domínio
  pom.py arch <raiz>                             registra o arch-check e liga as regras ao Surefire
  pom.py unico <pom> [--arch] [--dominio] [--kafka] [--grpc]   dependências que faltam
  pom.py vincular <pom-do-modulo>                adiciona o arch-check com escopo de teste
  pom.py remover <raiz> <runner> <modulo>        desfaz o registro de um módulo
"""
import sys
from xml.parsers import expat

ARCHUNIT = "1.4.2"
SUREFIRE = "maven-surefire-plugin"


class No:
    def __init__(self, tag, inicio):
        self.tag, self.inicio, self.filhos, self.texto = tag, inicio, [], ""
        self.fim_abertura = self.inicio_fecho = self.fim = None

    def filho(self, *caminho):
        no = self
        for tag in caminho:
            no = next((f for f in no.filhos if f.tag == tag), None)
            if no is None:
                return None
        return no

    def valor(self, *caminho):
        no = self.filho(*caminho)
        return no.texto.strip() if no else ""


class Pom:
    def __init__(self, caminho):
        self.caminho = caminho
        with open(caminho, "rb") as arquivo:
            self.dados = self.original = arquivo.read()
        self._ler()

    def _ler(self):
        parser, pilha = expat.ParserCreate(), [No("", 0)]

        def abre(tag, _):
            no = No(tag.split(":")[-1], parser.CurrentByteIndex)
            no.fim_abertura = self.dados.index(b">", no.inicio) + 1
            pilha[-1].filhos.append(no)
            pilha.append(no)

        def fecha(_):
            no = pilha.pop()
            no.inicio_fecho = parser.CurrentByteIndex
            vazio = self.dados[no.fim_abertura - 2:no.fim_abertura] == b"/>"
            no.fim = no.fim_abertura if vazio else self.dados.index(b">", no.inicio_fecho) + 1
            no.vazio = vazio

        def texto(dado):
            pilha[-1].texto += dado

        parser.StartElementHandler, parser.EndElementHandler, parser.CharacterDataHandler = abre, fecha, texto
        parser.Parse(self.dados, True)
        self.raiz = pilha[0].filhos[0]

    def _recuo(self, no):
        linha = self.dados.rfind(b"\n", 0, no.inicio) + 1
        antes = self.dados[linha:no.inicio]
        return antes.decode() if not antes.strip() else ""

    def inserir(self, pai, linhas):
        """Acrescenta as linhas como último filho de `pai`, no recuo dele."""
        recuo = self._recuo(pai)
        corpo = "".join(f"{recuo}  {linha}\n" for linha in linhas).encode()
        if pai.vazio:
            novo = f"<{pai.tag}>\n".encode() + corpo + f"{recuo}</{pai.tag}>".encode()
            self.dados = self.dados[:pai.inicio] + novo + self.dados[pai.fim:]
        else:
            linha = self.dados.rfind(b"\n", 0, pai.inicio_fecho) + 1
            if self.dados[linha:pai.inicio_fecho].strip():
                corpo, linha = b"\n" + corpo + recuo.encode(), pai.inicio_fecho
            self.dados = self.dados[:linha] + corpo + self.dados[linha:]
        self._ler()

    def garantir(self, *caminho):
        no = self.raiz
        for tag in caminho:
            if no.filho(tag) is None:
                marca = [n.tag for n in self._trilha(no)]
                self.inserir(no, [f"<{tag}>", f"</{tag}>"])
                no = self.raiz.filho(*marca) if marca else self.raiz
            no = no.filho(tag)
        return no

    def _trilha(self, alvo):
        def busca(no, trilha):
            if no is alvo:
                return trilha
            for f in no.filhos:
                achado = busca(f, trilha + [f])
                if achado is not None:
                    return achado
            return None
        return busca(self.raiz, []) or []

    def apagar(self, no):
        inicio = self.dados.rfind(b"\n", 0, no.inicio) + 1
        fim = no.fim
        if not self.dados[inicio:no.inicio].strip() and self.dados[fim:fim + 1] == b"\n":
            fim += 1
        else:
            inicio = no.inicio
        self.dados = self.dados[:inicio] + self.dados[fim:]
        self._ler()

    def achar(self, *caminho, artefato):
        pai = self.raiz.filho(*caminho)
        return next((f for f in pai.filhos if f.valor("artifactId") == artefato), None) if pai else None

    def dependencia(self, grupo, artefato, versao=None, escopo=None, gerenciada=False):
        caminho = ("dependencyManagement", "dependencies") if gerenciada else ("dependencies",)
        if self.achar(*caminho, artefato=artefato):
            return
        linhas = ["<dependency>", f"  <groupId>{grupo}</groupId>", f"  <artifactId>{artefato}</artifactId>"]
        if versao:
            linhas.append(f"  <version>{versao}</version>")
        if escopo:
            linhas.append(f"  <scope>{escopo}</scope>")
        self.inserir(self.garantir(*caminho), linhas + ["</dependency>"])

    def propriedade(self, nome, valor):
        props = self.garantir("properties")
        if props.filho(nome) is None:
            self.inserir(props, [f"<{nome}>{valor}</{nome}>"])

    def plugin_gerenciado(self, artefato, linhas):
        if not self.achar("build", "pluginManagement", "plugins", artefato=artefato):
            self.inserir(self.garantir("build", "pluginManagement", "plugins"), linhas)

    def registrar_modulo(self, modulo):
        modulos = self.garantir("modules")
        if not any(m.texto.strip() == modulo for m in modulos.filhos):
            self.inserir(modulos, [f"<module>{modulo}</module>"])

    def varrer_arch_check(self):
        """Sem dependenciesToScan as regras existem, mas nunca rodam nos módulos."""
        if not self.achar("build", "plugins", artefato=SUREFIRE):
            self.inserir(self.garantir("build", "plugins"),
                         ["<plugin>", f"  <artifactId>{SUREFIRE}</artifactId>", "</plugin>"])
        for tag in ("configuration", "dependenciesToScan"):
            plugin = self.achar("build", "plugins", artefato=SUREFIRE)
            pai = plugin if tag == "configuration" else plugin.filho("configuration")
            if pai.filho(tag) is None:
                self.inserir(pai, [f"<{tag}>", f"</{tag}>"])
        lista = self.achar("build", "plugins", artefato=SUREFIRE).filho("configuration", "dependenciesToScan")
        if not any(d.texto.strip().endswith(":arch-check") for d in lista.filhos):
            self.inserir(lista, ["<dependency>${project.groupId}:arch-check</dependency>"])

    def gravar(self):
        if self.dados != self.original:
            with open(self.caminho, "wb") as arquivo:
                arquivo.write(self.dados)


def info(caminho):
    raiz = Pom(caminho).raiz
    for campo in ("groupId", "artifactId", "version"):
        print(raiz.valor(campo) or raiz.valor("parent", campo))
    print("modular" if raiz.filho("modules") else "unico")


def modular(raiz, runner, modulo):
    pai, app = Pom(raiz), Pom(runner)
    pai.registrar_modulo(f"modules/{modulo}")
    pai.dependencia("${project.groupId}", modulo, "${project.version}", gerenciada=True)
    pai.plugin_gerenciado("jandex-maven-plugin", [
        "<plugin>", "  <groupId>io.smallrye</groupId>", "  <artifactId>jandex-maven-plugin</artifactId>",
        "  <version>3.5.3</version>", "  <executions>", "    <execution>", "      <id>make-index</id>",
        "      <goals>", "        <goal>jandex</goal>", "      </goals>", "    </execution>", "  </executions>",
        "</plugin>"])
    pai.plugin_gerenciado("quarkus-maven-plugin", [
        "<plugin>", "  <groupId>${quarkus.platform.group-id}</groupId>",
        "  <artifactId>quarkus-maven-plugin</artifactId>", "  <version>${quarkus.platform.version}</version>",
        "</plugin>"])
    app.dependencia("${project.groupId}", modulo)
    pai.gravar()
    app.gravar()


def arch(raiz):
    pai = Pom(raiz)
    pai.registrar_modulo("modules/arch-check")
    pai.propriedade("archunitVersion", ARCHUNIT)
    pai.dependencia("com.tngtech.archunit", "archunit-junit5", "${archunitVersion}", gerenciada=True)
    pai.dependencia("${project.groupId}", "arch-check", "${project.version}", "test", gerenciada=True)
    pai.varrer_arch_check()
    pai.gravar()


def unico(caminho, *opcoes):
    pom = Pom(caminho)
    if "--arch" in opcoes and not pom.achar("dependencies", artefato="archunit-junit5"):
        pom.propriedade("archunitVersion", ARCHUNIT)
        pom.dependencia("com.tngtech.archunit", "archunit-junit5", "${archunitVersion}", "test")
    if "--dominio" in opcoes:
        pom.dependencia("io.quarkus", "quarkus-rest-jackson")
        pom.dependencia("io.quarkus", "quarkus-hibernate-orm-panache")
        pom.dependencia("io.quarkus", "quarkus-hibernate-validator")
    if "--kafka" in opcoes:
        pom.dependencia("io.quarkus", "quarkus-messaging-kafka")
    if "--grpc" in opcoes:
        pom.dependencia("io.quarkus", "quarkus-grpc")
    pom.gravar()


def vincular(caminho):
    pom = Pom(caminho)
    pom.dependencia("${project.groupId}", "arch-check", escopo="test")
    pom.gravar()


def remover(raiz, runner, modulo):
    pai, app = Pom(raiz), Pom(runner)
    lista = pai.raiz.filho("modules")
    no = next((m for m in lista.filhos if m.texto.strip() == f"modules/{modulo}"), None) if lista else None
    if no:
        pai.apagar(no)
    for pom, caminho in ((pai, ("dependencyManagement", "dependencies")), (app, ("dependencies",))):
        no = pom.achar(*caminho, artefato=modulo)
        if no:
            pom.apagar(no)
    pai.gravar()
    app.gravar()


COMANDOS = {f.__name__: f for f in (info, modular, arch, unico, vincular, remover)}

if __name__ == "__main__":
    if len(sys.argv) < 3 or sys.argv[1] not in COMANDOS:
        sys.exit(__doc__)
    try:
        COMANDOS[sys.argv[1]](*sys.argv[2:])
    except (OSError, expat.ExpatError) as erro:
        sys.exit(f"❌ Erro ao ler o pom.xml: {erro}")
