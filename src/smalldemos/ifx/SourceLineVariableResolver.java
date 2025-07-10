package smalldemos.ifx;

import java.util.*;
import java.util.regex.*;

public class SourceLineVariableResolver {

    public static Optional<String> resolve(String logSection, List<String> sourceCodeLines, String targetName) {

        Matcher m = Pattern.compile("Source line: \\((\\d+)\\):.*").matcher(logSection);
        if (!m.find()) return Optional.empty();

        int sourceLineNum = Integer.parseInt(m.group(1)) - 1;
        if (sourceLineNum < 0 || sourceLineNum >= sourceCodeLines.size()) return Optional.empty();

        String codeLine = sourceCodeLines.get(sourceLineNum).trim();


        codeLine = codeLine.replaceAll("[=;(),{}]", " ");
        String[] tokens = codeLine.split("\\\\s+");


        if (targetName.startsWith("Variable")) {
            int index = extractIndex(targetName);
            return guessFromLocalVariable(index, logSection, tokens);
        } else if (targetName.startsWith("Field")) {
            int index = extractIndex(targetName);
            return guessFromField(index, codeLine);
        }

        return Optional.empty();
    }

    private static int extractIndex(String name) {
        Matcher m = Pattern.compile("\\\\[(\\\\d+)\\\\]").matcher(name);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static Optional<String> guessFromLocalVariable(int index, String logSection, String[] tokens) {
        Matcher m = Pattern.compile("Variable\\[" + index + "]:\\s+Name: (.*?),").matcher(logSection);
        if (m.find()) {
            String name = m.group(1).trim();
            return Optional.of(name);
        }

        if (index >= 0 && index < tokens.length) return Optional.of(tokens[index]);
        return Optional.empty();
    }

    private static Optional<String> guessFromField(int index, String codeLine) {

        Matcher m = Pattern.compile("this\\\\.(\\\\w+)").matcher(codeLine);
        int count = 0;
        while (m.find()) {
            if (count == index) return Optional.of(m.group(1));
            count++;
        }
        return Optional.empty();
    }
}
