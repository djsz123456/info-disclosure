package org.wlw.info.controller;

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
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.AddUserRequest;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.UpdateUserRequest;
import org.wlw.info.dto.UserVO;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.UserService;

@RestController
@RequestMapping("/api/system/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final OperationLogService operationLogService;

    @GetMapping("/list")
    public Result<PageResult<UserVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String institution) {
        return Result.success(userService.list(pageNum, pageSize, username, institution));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid AddUserRequest request) {
        userService.add(request);
        operationLogService.saveLog(currentUsername(), "ADD_USER", "新增用户:" + request.getUsername());
        return Result.success();
    }

    @PutMapping("/edit")
    public Result<Void> edit(@RequestBody @Valid UpdateUserRequest request) {
        userService.edit(request);
        operationLogService.saveLog(currentUsername(), "EDIT_USER", "编辑用户:" + request.getUsername());
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        operationLogService.saveLog(currentUsername(), "DELETE_USER", "删除用户(ID:" + id + ")");
        return Result.success();
    }

    @PutMapping("/changeStatus/{id}/{status}")
    public Result<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        userService.changeStatus(id, status);
        return Result.success();
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
