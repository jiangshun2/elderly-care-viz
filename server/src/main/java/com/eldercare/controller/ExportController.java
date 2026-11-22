package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.ExportService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "11 受控导出")
@RestController
@RequestMapping("/api/v1/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @Operation(summary = "导出能力说明")
    @GetMapping("/capabilities")
    public R<Map<String, Object>> capabilities(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(exportService.capabilities(principal));
    }

    @Operation(summary = "提交导出申请（个人账号走审批）")
    @PostMapping("/requests")
    public R<Map<String, Object>> submitRequest(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(exportService.submitRequest(payload, principal, request));
    }

    @Operation(summary = "导出申请列表")
    @GetMapping("/requests")
    public R<Map<String, Object>> listRequests(@RequestParam(required = false) String status, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(exportService.listRequests(status, principal));
    }

    @Operation(summary = "审批导出申请")
    @PostMapping("/requests/{id}/review")
    public R<Map<String, Object>> reviewRequest(@PathVariable String id, @RequestBody Map<String, Object> payload,
                                                HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String action = String.valueOf(payload.getOrDefault("action", "reject"));
        String note = String.valueOf(payload.getOrDefault("note", ""));
        return R.ok(exportService.reviewRequest(id, action, note, principal, request));
    }

    @Operation(summary = "凭令牌下载已审批的导出文件")
    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam String token, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        ExportService.CsvResult csv = exportService.downloadByToken(token, principal, request);
        byte[] body = csv.content().getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(csv.filename(), StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(body);
    }

    @Operation(summary = "导出 CSV（elders/orders/events）")
    @GetMapping("/{type}")
    public ResponseEntity<byte[]> export(@PathVariable String type,
                                         @RequestParam(required = false) String community,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "30") int days,
                                         HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        ExportService.CsvResult csv = exportService.export(type, community, keyword, days, principal, request);
        byte[] body = csv.content().getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(csv.filename(), StandardCharsets.UTF_8).build());
        headers.set("X-Export-Rows", String.valueOf(csv.rows()));
        return ResponseEntity.ok().headers(headers).body(body);
    }
}
