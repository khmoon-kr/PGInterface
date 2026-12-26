package com.nebp.pginterface.v2;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.source.doctree.DocCommentTree;
import com.sun.source.doctree.DocTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.lang.model.element.Modifier;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;

/**
 * {@code src/main/java/com/nebp/pginterface/v2} 이하 모든 패키지, 타입(클래스·인터페이스·레코드·열거형),
 * 메서드 및 명시적 생성자에 비어 있지 않은 Javadoc 주석이 존재하는지 자바 컴파일러 AST({@link DocTrees})로
 * 전수 검증하는 테스트입니다.
 */
class SourceDocumentationTest {

    private static final Path V2_SOURCE_ROOT = Path.of("src/main/java/com/nebp/pginterface/v2");

    /**
     * {@code com.nebp.pginterface.v2} 이하 모든 패키지 디렉터리에 {@code package-info.java}가 존재하며
     * 패키지 선언부 상단에 비어 있지 않은 Javadoc 주석이 작성되어 있는지 검증합니다.
     *
     * @throws IOException 소스 트리 탐색 또는 파싱 중 I/O 오류가 발생한 경우
     */
    @Test
    void allPackagesMustHaveDocumentedPackageInfo() throws IOException {
        List<Path> packageDirs;
        try (Stream<Path> walk = Files.walk(V2_SOURCE_ROOT)) {
            packageDirs = walk.filter(Files::isDirectory).sorted().toList();
        }

        List<String> missing = new ArrayList<>();
        List<Path> packageInfoFiles = new ArrayList<>();

        for (Path dir : packageDirs) {
            Path packageInfo = dir.resolve("package-info.java");
            if (!Files.isRegularFile(packageInfo)) {
                missing.add(dir + " -> package-info.java 파일 누락");
            } else {
                packageInfoFiles.add(packageInfo);
            }
        }

        if (!packageInfoFiles.isEmpty()) {
            ParsedSources parsed = parseSources(packageInfoFiles);
            for (CompilationUnitTree cu : parsed.compilationUnits()) {
                String relativePath = relativize(cu);
                if (cu.getPackage() == null) {
                    missing.add(relativePath + " -> package 선언 누락");
                    continue;
                }
                TreePath packagePath = new TreePath(new TreePath(cu), cu.getPackage());
                DocCommentTree docComment = parsed.docTrees().getDocCommentTree(packagePath);
                if (!hasNonBlankBody(docComment)) {
                    missing.add(relativePath + " -> package-info Javadoc 본문 누락");
                }
            }
        }

        assertThat(missing)
                .as("모든 패키지에는 역할을 설명하는 Javadoc이 포함된 package-info.java가 있어야 합니다.")
                .isEmpty();
    }

    /**
     * {@code package-info.java}를 제외한 모든 소스 파일의 최상위·중첩 타입(클래스·인터페이스·레코드·열거형)에
     * 클래스 책임 Javadoc이 작성되어 있는지 검증합니다.
     *
     * @throws IOException 소스 파일 탐색 또는 파싱 중 I/O 오류가 발생한 경우
     */
    @Test
    void allTypesMustHaveClassJavadoc() throws IOException {
        ParsedSources parsed = parseSources(listRegularJavaFiles());
        List<String> missing = new ArrayList<>();

        for (CompilationUnitTree cu : parsed.compilationUnits()) {
            String relativePath = relativize(cu);
            new TreePathScanner<Void, Void>() {
                @Override
                public Void visitClass(ClassTree node, Void unused) {
                    if (node.getSimpleName() == null || node.getSimpleName().isEmpty()) {
                        return null;
                    }
                    DocCommentTree docComment = parsed.docTrees().getDocCommentTree(getCurrentPath());
                    if (!hasNonBlankBody(docComment)) {
                        missing.add(relativePath + " -> type " + node.getSimpleName());
                    }
                    return super.visitClass(node, unused);
                }
            }.scan(cu, null);
        }

        assertThat(missing)
                .as("모든 클래스·인터페이스·record·enum에는 책임 설명 Javadoc이 있어야 합니다.")
                .isEmpty();
    }

    /**
     * {@code package-info.java}를 제외한 모든 소스 파일의 메서드와 명시적·Compact 생성자에
     * 동작을 설명하는 Javadoc이 작성되어 있는지 검증합니다.
     *
     * @throws IOException 소스 파일 탐색 또는 파싱 중 I/O 오류가 발생한 경우
     */
    @Test
    void allMethodsAndConstructorsMustHaveJavadoc() throws IOException {
        ParsedSources parsed = parseSources(listRegularJavaFiles());
        List<String> missing = new ArrayList<>();

        for (CompilationUnitTree cu : parsed.compilationUnits()) {
            String relativePath = relativize(cu);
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
                    DocCommentTree docComment = parsed.docTrees().getDocCommentTree(getCurrentPath());
                    if (!hasNonBlankBody(docComment)) {
                        missing.add(relativePath + " -> " + enclosingClass + "#" + node.getName());
                    }
                    return super.visitMethod(node, enclosingClass);
                }
            }.scan(cu, "");
        }

        assertThat(missing)
                .as("모든 메서드 및 명시적 생성자에는 역할을 설명하는 Javadoc이 있어야 합니다.")
                .isEmpty();
    }

    /**
     * {@code v2.provider..client.*Client} 클래스와 각 클래스에 선언된 모든 {@code public}
     * API 메서드 Javadoc에 공식 API 문서({@code https://...})를 가리키는 {@code @see} 링크가
     * 포함되어 있는지 검증합니다.
     *
     * @throws IOException 소스 파일 탐색 또는 파싱 중 I/O 오류가 발생한 경우
     */
    @Test
    void providerClientsAndPublicMethodsMustDeclareOfficialApiSeeLinks() throws IOException {
        List<Path> clientFiles = listRegularJavaFiles().stream()
                .filter(path -> {
                    String normalized = relativize(path).replace('\\', '/');
                    return normalized.startsWith("provider/")
                            && normalized.contains("/client/")
                            && normalized.endsWith("Client.java");
                })
                .toList();
        assertThat(clientFiles)
                .as("검증 대상 프로바이더 *Client.java 파일이 최소 1개 이상 존재해야 합니다.")
                .isNotEmpty();

        ParsedSources parsed = parseSources(clientFiles);
        List<String> missing = new ArrayList<>();

        for (CompilationUnitTree cu : parsed.compilationUnits()) {
            String relativePath = relativize(cu);
            new TreePathScanner<Void, String>() {
                @Override
                public Void visitClass(ClassTree node, String enclosingClass) {
                    if (node.getSimpleName() == null || node.getSimpleName().isEmpty()) {
                        return null;
                    }
                    String simpleName = node.getSimpleName().toString();
                    if (simpleName.endsWith("Client")
                            && !hasOfficialApiSeeLink(parsed.docTrees().getDocCommentTree(getCurrentPath()))) {
                        missing.add(relativePath + " -> type " + simpleName + " (@see https:// 링크 누락)");
                    }
                    return super.visitClass(node, simpleName);
                }

                @Override
                public Void visitMethod(MethodTree node, String enclosingClass) {
                    boolean isPublic = node.getModifiers().getFlags().contains(Modifier.PUBLIC);
                    boolean isConstructor = "<init>".contentEquals(node.getName());
                    if (isPublic && !isConstructor && enclosingClass.endsWith("Client")
                            && !hasOfficialApiSeeLink(parsed.docTrees().getDocCommentTree(getCurrentPath()))) {
                        missing.add(relativePath + " -> " + enclosingClass + "#" + node.getName()
                                + " (@see https:// 링크 누락)");
                    }
                    return super.visitMethod(node, enclosingClass);
                }
            }.scan(cu, "");
        }

        assertThat(missing)
                .as("모든 프로바이더 *Client 클래스 및 public API 메서드는 공식 문서 @see https:// 링크를 포함해야 합니다.")
                .isEmpty();
    }

    /**
     * {@code package-info.java}를 제외한 모든 일반 Java 소스 파일 경로 목록을 정렬해 반환합니다.
     *
     * @return 검사 대상 Java 소스 경로 리스트
     * @throws IOException 파일 시스템 탐색 중 오류가 발생한 경우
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
     * 지정된 Java 소스 파일들을 UTF-8 인코딩으로 파싱해 {@link CompilationUnitTree} 목록과
     * {@link DocTrees} 인스턴스를 반환합니다.
     *
     * @param files 파싱할 Java 소스 경로 목록
     * @return 파싱 결과 레코드
     * @throws IOException 파일 매니저 초기화·파싱·종료 중 오류가 발생한 경우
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
            return new ParsedSources(units, DocTrees.instance(task));
        }
    }

    /**
     * AST {@link CompilationUnitTree}의 소스 경로를 {@code V2_SOURCE_ROOT} 기준 상대 경로 문자열로 변환합니다.
     *
     * @param unit 컴파일 단위 AST
     * @return {@code V2_SOURCE_ROOT} 기준 상대 경로 문자열
     */
    private static String relativize(CompilationUnitTree unit) {
        Path source = Path.of(unit.getSourceFile().toUri());
        return relativize(source);
    }

    /**
     * 소스 파일 경로를 {@code V2_SOURCE_ROOT} 기준 상대 경로 문자열로 변환합니다.
     *
     * @param source 대상 소스 파일 경로
     * @return {@code V2_SOURCE_ROOT} 기준 상대 경로 문자열
     */
    private static String relativize(Path source) {
        Path root = V2_SOURCE_ROOT.toAbsolutePath().normalize();
        Path normalized = source.toAbsolutePath().normalize();
        return root.relativize(normalized).toString();
    }

    /**
     * Javadoc 트리가 존재하며 공백이 아닌 설명 본문을 포함하는지 확인합니다.
     *
     * @param docComment 검사할 {@link DocCommentTree}
     * @return 비어 있지 않은 본문이 있으면 {@code true}
     */
    private static boolean hasNonBlankBody(DocCommentTree docComment) {
        if (docComment == null) {
            return false;
        }
        String fullBody = docComment.getFullBody().stream()
                .map(Object::toString)
                .reduce("", String::concat);
        return !fullBody.isBlank();
    }

    /**
     * Javadoc 블록 태그 중 {@code https://} URL을 가리키는 {@code @see} 링크가
     * 최소 하나 이상 존재하는지 확인합니다.
     *
     * @param docComment 검사할 {@link DocCommentTree}
     * @return 공식 문서 {@code @see https://...} 링크가 있으면 {@code true}
     */
    private static boolean hasOfficialApiSeeLink(DocCommentTree docComment) {
        if (docComment == null) {
            return false;
        }
        return docComment.getBlockTags().stream()
                .filter(tag -> tag.getKind() == DocTree.Kind.SEE)
                .map(Object::toString)
                .anyMatch(text -> text.contains("https://"));
    }

    /**
     * AST 파싱 단위 목록과 {@link DocTrees} 조회기를 함께 전달하기 위한 내부 레코드입니다.
     *
     * @param compilationUnits 파싱된 컴파일 단위 목록
     * @param docTrees Javadoc 주석 조회용 {@link DocTrees} 인스턴스
     */
    private record ParsedSources(
            List<CompilationUnitTree> compilationUnits,
            DocTrees docTrees
    ) {
    }
}
