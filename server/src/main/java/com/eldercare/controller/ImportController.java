package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.ImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "12 CSV 导入")
@RestController
@RequestMapping("/api/v1/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    @Operation(summary = "导入能力说明")
    @GetMapping("/capabilities")
    public R<Map<String, Object>> capabilities(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(importService.capabilities(principal));
    }

    @Operation(summary = "下载导入模板（UTF-8 BOM，含表头与示例行）")
    @GetMapping("/templates/{type}")
    public ResponseEntity<byte[]> template(@PathVariable String type) {
        byte[] body = importService.template(type).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("模板-" + type + ".csv", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(body);
    }

    @Operation(summary = "导入 CSV（仅社区管理员）")
    @PostMapping("/{type}")
    public R<Map<String, Object>> importCsv(@PathVariable String type,
                                            @RequestBody(required = false) Map<String, Object> payload,
                                            HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        try {
            return R.ok(importService.importCsv(type, payload, principal, request));
        } catch (RuntimeException e) {
            // 事务已回滚，补写失败审计后再交给全局异常处理
            importService.recordFailure(type, payload, principal, request, e);
            throw e;
        }
    }
}
