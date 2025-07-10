package smalldemos.ifx;

import jbse.apps.run.RunParameters;
import jbse.apps.run.Run;

import jbse.jvm.Runner.Actions;

import static jbse.apps.run.RunParameters.DecisionProcedureType.Z3;
import static jbse.apps.run.RunParameters.StateFormatMode.TEXT;
import static jbse.apps.run.RunParameters.StepShowMode.*;

import jbse.jvm.exc.InitializationException;
import jbse.mem.exc.HeapMemoryExhaustedException;
import smalldemos.ifx.JBSELogTracer;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class RunIf {

    public static void main(String[] args) throws Exception {
        final RunParameters p = new RunParameters();
        set(p);
        final Run r = new Run(p);

        long startTime = System.nanoTime();
        r.run();
        long endTime = System.nanoTime();
        long durationInNano = endTime - startTime;
        double durationInMillis = durationInNano / 1_000_000.0;
        System.out.println("Runtime" + durationInMillis + " ms");

        System.out.println(p.getOutputFilePath().toString());
        System.out.println(p.getMethodSignature().getClassName());
        String filePath = p.getOutputFilePath().toString();

        String className = p.getMethodSignature().getClassName();
        String binaryName = className.replace('/', '.');

        int branchCount = countBranches(filePath);
        System.out.println("Visited branches: " + branchCount);
        hasTraceCut(filePath);

        List<JBSELogTracer.PathResult> results = JBSELogTracer.trace(filePath, "Variable[1]");
        for (JBSELogTracer.PathResult result : results) {
            System.out.println(result);
        }

        JBSEFullMapper.run(binaryName, filePath);


    }

    private static void set(RunParameters p) {
        p.addUserClasspath("./bin");
        p.setJBSELibPath("Y:\\code\\java\\jbse\\build\\libs\\jbse-0.11.0-SNAPSHOT.jar");
        p.setMethodSignature("smalldemos/ifx/StringManipulationDemos", "(Ljava/lang/String;)V", "demoDerived");

        //p.setHeapScope(2, "java/util/LinkedList");
        //p.setHeapScope(10, "java/util/LinkedList$Node");

        p.setDepthScope(70);
        p.setCountScope(1000);
        p.setMaxHeapSize(10000);

        p.setDecisionProcedureType(Z3);
        p.setExternalDecisionProcedurePath("Y:/code/java/tool/z3/z3-4.12.4-x64-win/bin/z3");
        p.setOutputFilePath("./out/StringManipulationDemos_demoDerived_METHOD_z3.txt");
        p.setStateFormatMode(TEXT);
        //p.setStepShowMode(LEAVES);
        p.setStepShowMode(METHOD);
    }

    /** count branches */
    private static int countBranches(String logPath) throws Exception {
        Pattern idPat = Pattern.compile("(\\.[0-9.]+)\\[");
        Set<String> ids = new HashSet<>();
        try (Stream<String> lines = Files.lines(Paths.get(logPath))) {
            lines.forEach(l -> {
                Matcher m = idPat.matcher(l);
                if (m.find()) ids.add(m.group(1));
            });
        }
        return ids.size();
    }

    /** TRACE CUT */
    private static void hasTraceCut(String logPath) throws Exception {
        boolean depthHit = false;
        boolean countHit = false;
        boolean exceptionHit = false;

        try (Stream<String> lines = Files.lines(Paths.get(logPath))) {
            for (Iterator<String> it = lines.iterator(); it.hasNext();) {
                String l = it.next().toLowerCase(Locale.ROOT);

                if (l.contains("path exhausted depth scope"))  depthHit = true;
                if (l.contains("path exhausted count scope"))  countHit = true;
                if (l.contains("raised exception:"))           exceptionHit = true;

                // 三个都已捕获就提前结束
                if (depthHit && countHit && exceptionHit) break;
            }
        }

        // === 统一输出提示 ===
        if (!depthHit && !countHit && !exceptionHit) {
            System.out.println("✓ All paths explored — no scope limits hit and no runtime exceptions.");
            return;
        }
        if (depthHit)     System.out.println("⚠ depthScope limit reached — consider increasing depthScope.");
        if (countHit)     System.out.println("⚠ countScope limit reached — consider increasing countScope.");
        if (exceptionHit) System.out.println("⚠ MaxHeapSize limit reached — consider increasing MaxHeapSize.");
    }

}
