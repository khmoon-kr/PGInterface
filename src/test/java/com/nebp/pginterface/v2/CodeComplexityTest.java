package com.nebp.pginterface.v2;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.CaseTree;
import com.sun.source.tree.CatchTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ConditionalExpressionTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.LineMap;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;

/**
 * 프로덕션 소스({@code src/main/java/com/nebp/pginterface/v2})의 클래스 비대화 및 메서드 복잡도 과다를
 * 자바 컴파일러 AST로 자동 점검하여 단일 책임 원칙(SRP) 준수를 검증하는 테스트입니다.
 */
class CodeComplexityTest {

    private static final Path V2_SOURCE_ROOT = Path.of("src/main/java/com/nebp/pginterface/v2");
    private static final int MAX_FILE_LINES = 320;
    private static final int MAX_METHODS_PER_CLASS = 12;
    private static final int MAX_METHOD_BODY_LINES = 45;
    private static final int MAX_CYCLOMATIC_COMPLEXITY = 10;

    /**
     * 모든 소스 파일의 전체 줄 수({@value #MAX_FILE_LINES}줄 이하)와 클래스별 직접 선언 메서드·생성자 수
     * ({@value #MAX_METHODS_PER_CLASS}개 이하)가 상한 이내인지 검증합니다.
     *
     * @throws IOException 소스 파일 탐색 또는 AST 파싱 중 오류가 발생한 경우
     */
    @Test
    void classesMustNotExceedSizeOrMethodCountLimits() throws IOException {
        List<Path> files = listRegularJavaFiles();
        ParsedSources parsed = parseSources(files);
        List<String> violations = new ArrayList<>();

        for (Path file : files) {
            int lineCount = Files.readAllLines(file, StandardCharsets.UTF_8).size();
            if (lineCount > MAX_FILE_LINES) {
                violations.add(relativize(file) + " -> 파일 줄 수 초과 (" + lineCount + " > " + MAX_FILE_LINES + ")");
            }
        }

        for (CompilationUnitTree cu : parsed.compilationUnits()) {
            String relativePath = relativize(cu);
            new TreePathScanner<Void, Void>() {
                @Override
                public Void visitClass(ClassTree node, Void unused) {
                    if (node.getSimpleName() == null || node.getSimpleName().isEmpty()) {
                        return null;
                    }
                    long methodCount = node.getMembers().stream()
                            .filter(MethodTree.class::isInstance)
                            .count();
                    if (methodCount > MAX_METHODS_PER_CLASS) {
                        violations.add(relativePath + " -> " + node.getSimpleName()
                                + " 메서드·생성자 수 초과 (" + methodCount + " > " + MAX_METHODS_PER_CLASS + ")");
                    }
                    return super.visitClass(node, unused);
                }
            }.scan(cu, null);
        }

        assertThat(violations)
                .as("하나의 파일·클래스가 너무 크거나 지나치게 많은 메서드를 가지면 단일 책임을 분리해야 합니다.")
                .isEmpty();
    }

    /**
     * 본문이 있는 모든 메서드·생성자의 본문 길이({@value #MAX_METHOD_BODY_LINES}줄 이하)와
     * McCabe 순환 복잡도({@value #MAX_CYCLOMATIC_COMPLEXITY} 이하)가 상한 이내인지 검증합니다.
     *
     * @throws IOException 소스 파일 탐색 또는 AST 파싱 중 오류가 발생한 경우
     */
    @Test
    void methodsMustNotExceedBodyLengthOrCyclomaticComplexityLimits() throws IOException {
        ParsedSources parsed = parseSources(listRegularJavaFiles());
        List<String> violations = new ArrayList<>();

        for (CompilationUnitTree cu : parsed.compilationUnits()) {
            String relativePath = relativize(cu);
            LineMap lineMap = cu.getLineMap();
            new TreePathScanner<Void, String>() {
                @Override
                public Void visitClass(ClassTree node, String enclosingClass) {
                    if (node.getSimpleName() == null || node.getSimpleName().isEmpty()) {
                        return null;
                    }
                    return super.visitClass(node, node.getSimpleName().toString());
                }

                @Override
                public Void visitMethod(MethodTree node, String enclosingClass) {
                    if (node.getBody() != null) {
                        long bodyLines = measureBodyLines(cu, lineMap, parsed.positions(), node);
                        if (bodyLines > MAX_METHOD_BODY_LINES) {
                            violations.add(relativePath + " -> " + enclosingClass + "#" + node.getName()
                                    + " 본문 줄 수 초과 (" + bodyLines + " > " + MAX_METHOD_BODY_LINES + ")");
                        }
                        int complexity = calculateCyclomaticComplexity(node);
                        if (complexity > MAX_CYCLOMATIC_COMPLEXITY) {
                            violations.add(relativePath + " -> " + enclosingClass + "#" + node.getName()
                                    + " 순환 복잡도 초과 (" + complexity + " > " + MAX_CYCLOMATIC_COMPLEXITY + ")");
                        }
                    }
                    return super.visitMethod(node, enclosingClass);
                }
            }.scan(cu, "");
        }

        assertThat(violations)
                .as("하나의 메서드가 너무 길거나 분기 복잡도가 높으면 작은 협력 메서드로 분리해야 합니다.")
                .isEmpty();
    }

    /**
     * 메서드 본문 시작 줄부터 종료 줄까지의 줄 수를 계산합니다.
     *
     * @param cu 컴파일 단위 AST
     * @param lineMap 줄 번호 매핑 정보
     * @param positions AST 소스 위치 조회기
     * @param method 측정 대상 메서드 AST
     * @return 메서드 본문 줄 수
     */
    private static long measureBodyLines(
            CompilationUnitTree cu,
            LineMap lineMap,
            SourcePositions positions,
            MethodTree method
    ) {
        long startPos = positions.getStartPosition(cu, method.getBody());
        long endPos = positions.getEndPosition(cu, method.getBody());
        if (startPos < 0 || endPos < 0) {
            return 0;
        }
        return lineMap.getLineNumber(endPos) - lineMap.getLineNumber(startPos) + 1;
    }

    /**
     * 메서드 본문 AST를 순회해 기본 경로(1)에 분기·반복·예외 포착·삼항·논리 연산자 수를 합산한
     * McCabe 순환 복잡도를 계산합니다.
     *
     * @param method 복잡도를 측정할 메서드 AST
     * @return 계산된 순환 복잡도 정수값
     */
    private static int calculateCyclomaticComplexity(MethodTree method) {
        int[] branches = { 0 };
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitClass(ClassTree node, Void unused) {
                return null;
            }

            @Override
            public Void visitIf(IfTree node, Void unused) {
                branches[0]++;
                return super.visitIf(node, unused);
            }

            @Override
            public Void visitForLoop(ForLoopTree node, Void unused) {
                branches[0]++;
                return super.visitForLoop(node, unused);
            }

            @Override
            public Void visitEnhancedForLoop(EnhancedForLoopTree node, Void unused) {
                branches[0]++;
                return super.visitEnhancedForLoop(node, unused);
            }

            @Override
            public Void visitWhileLoop(WhileLoopTree node, Void unused) {
                branches[0]++;
                return super.visitWhileLoop(node, unused);
            }

            @Override
            public Void visitDoWhileLoop(DoWhileLoopTree node, Void unused) {
                branches[0]++;
                return super.visitDoWhileLoop(node, unused);
            }

            @Override
            public Void visitCatch(CatchTree node, Void unused) {
                branches[0]++;
                return super.visitCatch(node, unused);
            }

            @Override
            public Void visitConditionalExpression(ConditionalExpressionTree node, Void unused) {
                branches[0]++;
                return super.visitConditionalExpression(node, unused);
            }

            @Override
            public Void visitCase(CaseTree node, Void unused) {
                if (!node.getExpressions().isEmpty()) {
                    branches[0]++;
                }
                return super.visitCase(node, unused);
            }

            @Override
            public Void visitBinary(BinaryTree node, Void unused) {
                if (node.getKind() == Tree.Kind.CONDITIONAL_AND
                        || node.getKind() == Tree.Kind.CONDITIONAL_OR) {
                    branches[0]++;
                }
                return super.visitBinary(node, unused);
            }
        }.scan(method.getBody(), null);
        return 1 + branches[0];
    }

    /**
     * {@code package-info.java}를 제외한 프로덕션 Java 소스 파일 목록을 정렬해 반환합니다.
     *
     * @return 검사 대상 Java 소스 경로 목록
     * @throws IOException 디렉터리 순회 중 오류가 발생한 경우
     */
    private static List<Path> listRegularJavaFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(V2_SOURCE_ROOT)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(path -> !"package-info.java".equals(path.getFileName().toString()))
                    .sorted()
                    .toList();
        }
    }

    /**
     * 지정된 Java 소스 파일들을 UTF-8로 파싱해 AST 목록과 위치 조회기를 반환합니다.
     *
     * @param files 파싱할 Java 소스 경로 목록
     * @return 파싱 결과 레코드
     * @throws IOException 파일 매니저 초기화 또는 파싱 중 오류가 발생한 경우
     */
    private static ParsedSources parseSources(List<Path> files) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertThat(compiler)
                .as("JDK system JavaCompiler가 필요합니다.")
                .isNotNull();

        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> fileObjects = fileManager.getJavaFileObjectsFromPaths(files);
            JavacTask task = (JavacTask) compiler.getTask(
                    null,
                    fileManager,
                    null,
                    List.of("--release", "17", "-encoding", "UTF-8"),
                    null,
                    fileObjects
            );
            Iterable<? extends CompilationUnitTree> parsed = task.parse();
            List<CompilationUnitTree> units = new ArrayList<>();
            parsed.forEach(units::add);
            SourcePositions positions = Trees.instance(task).getSourcePositions();
            return new ParsedSources(units, positions);
        }
    }

    /**
     * 컴파일 단위 경로를 {@code V2_SOURCE_ROOT} 기준 상대 경로로 변환합니다.
     *
     * @param unit 컴파일 단위 AST
     * @return 상대 경로 문자열
     */
    private static String relativize(CompilationUnitTree unit) {
        return relativize(Path.of(unit.getSourceFile().toUri()));
    }

    /**
     * 절대/상대 경로를 {@code V2_SOURCE_ROOT} 기준 상대 경로 문자열로 변환합니다.
     *
     * @param file 대상 파일 경로
     * @return 상대 경로 문자열
     */
    private static String relativize(Path file) {
        Path root = V2_SOURCE_ROOT.toAbsolutePath().normalize();
        Path target = file.toAbsolutePath().normalize();
        return root.relativize(target).toString();
    }

    /**
     * AST 파싱 결과와 소스 위치 조회기를 함께 보관하는 내부 레코드입니다.
     *
     * @param compilationUnits 파싱된 컴파일 단위 목록
     * @param positions AST 노드 소스 위치 조회기
     */
    private record ParsedSources(
            List<CompilationUnitTree> compilationUnits,
            SourcePositions positions
    ) {
    }
}
