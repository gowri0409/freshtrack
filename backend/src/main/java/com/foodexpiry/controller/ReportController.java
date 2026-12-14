package com.foodexpiry.controller;

import com.foodexpiry.dto.ReportDtos.ReportResponse;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.security.AppUserDetails;
import com.foodexpiry.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports & analytics")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public ReportResponse report(@AuthenticationPrincipal AppUserDetails user,
                                 @RequestParam(defaultValue = "6") int months) {
        if (months < 1 || months > 24) {
            throw new BadRequestException("months must be between 1 and 24");
        }
        return reportService.report(user.getId(), months);
    }
}
