package org.wlw.info.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.Result;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.InstitutionMapper;

import java.util.List;

@RestController
@RequestMapping("/api/system/institution")
@RequiredArgsConstructor
public class InstitutionController {

    private final InstitutionMapper institutionMapper;

    @GetMapping("/list")
    public Result<List<SysInstitution>> list() {
        return Result.success(institutionMapper.selectList(null));
    }
}
