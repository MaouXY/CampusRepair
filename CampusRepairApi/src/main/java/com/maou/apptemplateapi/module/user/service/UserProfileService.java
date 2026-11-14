package com.maou.apptemplateapi.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maou.apptemplateapi.common.enums.UserRole;
import com.maou.apptemplateapi.common.exception.BusinessException;
import com.maou.apptemplateapi.common.exception.ErrorCode;
import com.maou.apptemplateapi.common.result.PageResult;
import com.maou.apptemplateapi.common.security.CurrentUser;
import com.maou.apptemplateapi.common.security.CurrentUserProvider;
import com.maou.apptemplateapi.module.user.dto.AdminUserProfileRequest;
import com.maou.apptemplateapi.module.user.dto.AdminUserProfileResponse;
import com.maou.apptemplateapi.module.user.entity.UserProfile;
import com.maou.apptemplateapi.module.user.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 学生/老师信息档案维护。仅一级管理员（SUPER_ADMIN）可访问，二级管理员有权派单但看不到这些档案。
 * 档案本身不参与登录认证：报修、评价等业务仍由 user_account 中的账号承担。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private static final Set<String> PROFILE_TYPES = Set.of("STUDENT", "TEACHER");

    private final UserProfileMapper userProfileMapper;

    public PageResult<AdminUserProfileResponse> listUserProfiles(String profileType, String keyword,
                                                                 long page, long size) {
        requireSuperAdmin("admin-list-user-profile");
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getDeleted, 0);
        if (StringUtils.hasText(profileType)) {
            String normalizedType = normalizeType(profileType, "admin-list-user-profile");
            wrapper.eq(UserProfile::getProfileType, normalizedType);
        }
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(nested -> nested.like(UserProfile::getProfileNo, trimmed)
                    .or().like(UserProfile::getRealName, trimmed)
                    .or().like(UserProfile::getDormBuilding, trimmed));
        }
        wrapper.orderByAsc(UserProfile::getProfileType)
                .orderByAsc(UserProfile::getProfileNo);
        Page<UserProfile> result = userProfileMapper.selectPage(new Page<>(safePage(page), safeSize(size)), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public AdminUserProfileResponse createUserProfile(AdminUserProfileRequest request) {
        requireSuperAdmin("admin-create-user-profile");
        UserProfile profile = new UserProfile();
        apply(profile, request);
        try {
            userProfileMapper.insert(profile);
        } catch (DuplicateKeyException exception) {
            log.warn("user profile duplicated, scenario=admin-create-user-profile, profileNo={}",
                    request.profileNo(), exception);
            throw new BusinessException(ErrorCode.MANAGEMENT_DATA_DUPLICATED);
        }
        return toResponse(userProfileMapper.selectById(profile.getId()));
    }

    @Transactional
    public AdminUserProfileResponse updateUserProfile(Long id, AdminUserProfileRequest request) {
        requireSuperAdmin("admin-update-user-profile");
        UserProfile profile = requireProfile(id, "admin-update-user-profile");
        apply(profile, request);
        try {
            userProfileMapper.updateById(profile);
        } catch (DuplicateKeyException exception) {
            log.warn("user profile duplicated, scenario=admin-update-user-profile, profileId={}, profileNo={}",
                    id, request.profileNo(), exception);
            throw new BusinessException(ErrorCode.MANAGEMENT_DATA_DUPLICATED);
        }
        return toResponse(userProfileMapper.selectById(id));
    }

    @Transactional
    public void deleteUserProfile(Long id) {
        requireSuperAdmin("admin-delete-user-profile");
        requireProfile(id, "admin-delete-user-profile");
        userProfileMapper.deleteById(id);
    }

    private void apply(UserProfile profile, AdminUserProfileRequest request) {
        String type = normalizeType(request.profileType(), "admin-save-user-profile");
        profile.setProfileNo(request.profileNo().trim());
        profile.setProfileType(type);
        profile.setRealName(request.realName().trim());
        profile.setPhone(trimToNull(request.phone()));
        profile.setCollege(trimToNull(request.college()));
        // 宿舍楼只对学生有意义，老师统一置空，避免脏数据混进宿舍统计
        profile.setDormBuilding("STUDENT".equals(type) ? trimToNull(request.dormBuilding()) : null);
        profile.setEnabled(request.enabled());
        profile.setRemark(trimToNull(request.remark()));
    }

    private String normalizeType(String profileType, String scenario) {
        String normalized = profileType == null ? "" : profileType.trim().toUpperCase(Locale.ROOT);
        if (!PROFILE_TYPES.contains(normalized)) {
            log.warn("user profile type invalid, scenario={}, profileType={}", scenario, profileType);
            throw new BusinessException(ErrorCode.MANAGEMENT_DATA_INVALID);
        }
        return normalized;
    }

    private UserProfile requireProfile(Long id, String scenario) {
        UserProfile profile = userProfileMapper.selectById(id);
        if (profile == null || profile.getDeleted() != 0) {
            log.warn("user profile not found, scenario={}, profileId={}", scenario, id);
            throw new BusinessException(ErrorCode.MANAGEMENT_DATA_NOT_FOUND);
        }
        return profile;
    }

    private CurrentUser requireSuperAdmin(String scenario) {
        CurrentUser currentUser = CurrentUserProvider.require();
        if (currentUser.getRole() != UserRole.SUPER_ADMIN) {
            log.warn("user profile role denied, scenario={}, userId={}, roleCode={}",
                    scenario, currentUser.getId(), currentUser.getRoleCode());
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return currentUser;
    }

    private AdminUserProfileResponse toResponse(UserProfile profile) {
        return new AdminUserProfileResponse(profile.getId(), profile.getProfileNo(), profile.getProfileType(),
                profile.getRealName(), profile.getPhone(), profile.getCollege(), profile.getDormBuilding(),
                profile.getEnabled(), profile.getRemark(), profile.getCreatedAt(), profile.getUpdatedAt());
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private long safePage(long page) {
        return page < 1 ? 1 : page;
    }

    private long safeSize(long size) {
        return size < 1 ? 10 : Math.min(size, 100);
    }

    /**
     * 供后续统计/下拉复用：按类型列出启用的档案编号。
     */
    public List<String> listEnabledProfileNos(String profileType) {
        String normalizedType = normalizeType(profileType, "list-enabled-profile-nos");
        return userProfileMapper.selectList(new LambdaQueryWrapper<UserProfile>()
                        .eq(UserProfile::getDeleted, 0)
                        .eq(UserProfile::getProfileType, normalizedType)
                        .eq(UserProfile::getEnabled, 1))
                .stream().map(UserProfile::getProfileNo).toList();
    }
}
