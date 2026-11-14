package com.maou.apptemplateapi.module.user.controller;

import com.maou.apptemplateapi.common.result.ApiResponse;
import com.maou.apptemplateapi.common.result.PageResult;
import com.maou.apptemplateapi.module.user.dto.AdminUserProfileRequest;
import com.maou.apptemplateapi.module.user.dto.AdminUserProfileResponse;
import com.maou.apptemplateapi.module.user.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生/老师信息档案维护接口，仅一级管理员可用。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/user-profiles")
public class AdminUserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping
    public ApiResponse<PageResult<AdminUserProfileResponse>> list(
            @RequestParam(required = false) String profileType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.success(userProfileService.listUserProfiles(profileType, keyword, page, size));
    }

    @PostMapping
    public ApiResponse<AdminUserProfileResponse> create(@Valid @RequestBody AdminUserProfileRequest request) {
        return ApiResponse.success(userProfileService.createUserProfile(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminUserProfileResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserProfileRequest request) {
        return ApiResponse.success(userProfileService.updateUserProfile(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        userProfileService.deleteUserProfile(id);
        return ApiResponse.success(null);
    }
}
