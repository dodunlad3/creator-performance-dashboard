package com.creatordash.data;

import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/data")
@Tag(name = "Data management", description = "Demo data and CSV export")
public class DataController {

    private final DemoDataService demoDataService;
    private final CsvExportService csvExportService;

    public DataController(DemoDataService demoDataService, CsvExportService csvExportService) {
        this.demoDataService = demoDataService;
        this.csvExportService = csvExportService;
    }

    @PostMapping("/demo")
    @Operation(summary = "Load demo data (replaces any previous demo data)")
    public ResponseEntity<Void> seedDemo(@AuthenticationPrincipal UserPrincipal principal) {
        demoDataService.seed(principal.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/demo")
    @Operation(summary = "Remove all demo data, leaving real entries untouched")
    public ResponseEntity<Void> clearDemo(@AuthenticationPrincipal UserPrincipal principal) {
        demoDataService.clear(principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/export/videos")
    @Operation(summary = "Export all videos as CSV")
    public ResponseEntity<String> exportVideos(@AuthenticationPrincipal UserPrincipal principal) {
        return csvResponse("videos.csv", csvExportService.exportVideos(principal.getId()));
    }

    @GetMapping("/export/livestreams")
    @Operation(summary = "Export all livestreams as CSV")
    public ResponseEntity<String> exportLivestreams(@AuthenticationPrincipal UserPrincipal principal) {
        return csvResponse("livestreams.csv", csvExportService.exportLivestreams(principal.getId()));
    }

    private ResponseEntity<String> csvResponse(String filename, String body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(body);
    }
}
