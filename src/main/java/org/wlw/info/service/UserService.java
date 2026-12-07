package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.AddUserRequest;
import org.wlw.info.dto.ChangePasswordRequest;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.UpdateUserRequest;
import org.wlw.info.dto.UserVO;
import org.wlw.info.entity.SysUser;

public interface UserService extends IService<SysUser> {

    SysUser findByUsername(String username);

    PageResult<UserVO> list(int pageNum, int pageSize, String username, String institution);

    void add(AddUserRequest request);

    void edit(UpdateUserRequest request);

    void delete(Long id);

    void changeStatus(Long id, Integer status);

    void changePassword(String username, ChangePasswordRequest request);
}
