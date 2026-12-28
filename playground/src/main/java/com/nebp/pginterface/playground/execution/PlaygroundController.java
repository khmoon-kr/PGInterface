package com.nebp.pginterface.playground.execution;

import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import com.nebp.pginterface.playground.catalog.PgCatalogRegistry;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteCommand;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 플레이그라운드 프론트엔드에 6개 PG · 62개 API 카탈로그({@code GET /api/playground/catalog})와
 * 실제 {@code PGInterface} End-to-End 실행 엔드포인트({@code POST /api/playground/execute})를 노출하는 컨트롤러입니다.
 */
@RestController
@RequestMapping("/api/playground")
public class PlaygroundController {

    private final PgCatalogRegistry catalogRegistry;
    private final PlaygroundExecutionService executionService;

    public PlaygroundController(
            PgCatalogRegistry catalogRegistry,
            PlaygroundExecutionService executionService
    ) {
        this.catalogRegistry = catalogRegistry;
        this.executionService = executionService;
    }

    @GetMapping("/catalog")
    public List<PgProviderSpec> getCatalog() {
        return catalogRegistry.listProviders();
    }

    @PostMapping("/execute")
    public PlaygroundExecuteResult execute(
            @RequestBody PlaygroundExecuteCommand command,
            HttpServletRequest servletRequest
    ) {
        return executionService.execute(command, servletRequest.getLocalPort());
    }
}
