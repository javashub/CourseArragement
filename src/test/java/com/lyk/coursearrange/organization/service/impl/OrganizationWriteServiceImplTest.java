package com.lyk.coursearrange.organization.service.impl;

import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgCampus;
import com.lyk.coursearrange.organization.entity.OrgCollege;
import com.lyk.coursearrange.organization.entity.OrgStage;
import com.lyk.coursearrange.organization.service.OrgCampusService;
import com.lyk.coursearrange.organization.service.OrgCollegeService;
import com.lyk.coursearrange.organization.service.OrgStageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 组织架构写服务（校区 / 学院 / 学段）测试。
 *
 * 重点回归逻辑删除：实体 deleted 标注了 @TableLogic，MyBatis-Plus 生成 UPDATE 时会剔除该列，
 * 因此「setDeleted(1) + updateById」不会真正置位 deleted；删除必须走 removeById。
 * 本测试断言三者一律调用 removeById 且不再调用 updateById，防止缺陷回潮。
 */
@ExtendWith(MockitoExtension.class)
class OrganizationWriteServiceImplTest {

    @Mock
    private OrgCampusService campusService;

    @Mock
    private OrgCollegeService collegeService;

    @Mock
    private OrgStageService stageService;

    @InjectMocks
    private OrganizationWriteServiceImpl organizationWriteService;

    /**
     * 删除已存在校区时，必须调用逻辑删除方法 removeById，且不得用 updateById 兜底。
     */
    @Test
    void deleteCampusShouldUseRemoveById() {
        OrgCampus campus = new OrgCampus();
        campus.setId(16L);
        campus.setCampusCode("SE26C01");
        campus.setDeleted(0);
        when(campusService.getById(16L)).thenReturn(campus);

        organizationWriteService.deleteCampus(16L);

        verify(campusService).removeById(16L);
        verify(campusService, never()).updateById(any(OrgCampus.class));
    }

    /**
     * 删除已存在学院时同样必须走 removeById。
     */
    @Test
    void deleteCollegeShouldUseRemoveById() {
        OrgCollege college = new OrgCollege();
        college.setId(20L);
        college.setCollegeCode("COL_01");
        college.setDeleted(0);
        when(collegeService.getById(20L)).thenReturn(college);

        organizationWriteService.deleteCollege(20L);

        verify(collegeService).removeById(20L);
        verify(collegeService, never()).updateById(any(OrgCollege.class));
    }

    /**
     * 删除已存在学段时同样必须走 removeById。
     */
    @Test
    void deleteStageShouldUseRemoveById() {
        OrgStage stage = new OrgStage();
        stage.setId(30L);
        stage.setStageCode("STG_01");
        stage.setDeleted(0);
        when(stageService.getById(30L)).thenReturn(stage);

        organizationWriteService.deleteStage(30L);

        verify(stageService).removeById(30L);
        verify(stageService, never()).updateById(any(OrgStage.class));
    }

    /**
     * 记录不存在或已被逻辑删除时抛出 NOT_FOUND，且不得再触发任何删除动作。
     */
    @Test
    void deleteCampusShouldThrowWhenMissing() {
        when(campusService.getById(99L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> organizationWriteService.deleteCampus(99L));

        assertEquals(ResultCode.NOT_FOUND.getCode(), exception.getCode());
        assertEquals("校区不存在", exception.getMessage());
        verify(campusService, never()).removeById(anyLong());
    }
}
