package ${package};

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.lang.FailureDisplayFormat;
import com.tngtech.archunit.lang.FailureMessages;
import com.tngtech.archunit.lang.Priority;

import java.util.stream.Collectors;

public class CustomFailureFormatter implements FailureDisplayFormat {

    static String formatFailure(String ruleDescription, String priority, String failureDetails) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("Regra: ").append(ruleDescription).append("\n");
        sb.append("Prioridade: ").append(priority).append("\n");
        sb.append("Mensagens de falha:\n");
        sb.append(failureDetails.indent(4));
        return sb.toString();
    }

    @Override
    public String formatFailure(HasDescription rule, FailureMessages failureMessages, Priority priority) {
        String failureDetails = failureMessages.stream()
                .map(message -> message.replaceAll("<(?:\\w+\\.)+([A-Z][^>]*)>", "<$1>"))
                .collect(Collectors.joining(System.lineSeparator()));
        return formatFailure(rule.getDescription(), priority.toString(), failureDetails);
    }

}
