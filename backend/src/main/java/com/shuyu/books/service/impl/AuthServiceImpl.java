package com.shuyu.books.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.shuyu.books.common.BusinessException;
import com.shuyu.books.dto.LoginDTO;
import com.shuyu.books.dto.RegisterDTO;
import com.shuyu.books.entity.SysUser;
import com.shuyu.books.mapper.SysUserMapper;
import com.shuyu.books.service.AuthService;
import com.shuyu.books.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 用户认证业务层实现类。
 */
@Service // 告诉 Spring 把这个类交给容器管理，作为业务层组件
public class AuthServiceImpl implements AuthService {

    @Autowired // 从 Spring 容器里自动注入 SysUserMapper，用来操作 sys_user 表
    private SysUserMapper sysUserMapper;

    @Override
    public UserVO register(RegisterDTO registerDTO) {
        // 1. 去掉用户名前后的空格，避免误输入空格导致重复或登录不上
        String username = registerDTO.getUsername().trim();

        // 2. 用 MyBatis-Plus 的 QueryWrapper 拼一个条件：WHERE username = ?
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        SysUser existUser = sysUserMapper.selectOne(queryWrapper);
        if (existUser != null) {
            throw new BusinessException(400, "该用户名已被注册，请换一个试试");
        }

        // 3. 组装新的用户实体准备存进数据库
        SysUser newUser = new SysUser();
        newUser.setUsername(username);
        // 本阶段先按计划直接存储明文密码，后续课程再换成加密方式
        newUser.setPasswordHash(registerDTO.getPassword());

        // 如果前端没填昵称，就默认拿用户名当作昵称
        String nickname = registerDTO.getNickname();
        if (nickname == null || nickname.trim().isEmpty()) {
            newUser.setNickname(username);
        } else {
            newUser.setNickname(nickname.trim());
        }

        // 注册接口统一默认赋予普通读者角色 USER，防止被恶意注册成管理员
        newUser.setRole("USER");
        newUser.setStatus(1);

        // 4. 调用 BaseMapper 自带的 insert 方法直接插入数据库（会自动回填自增 id）
        sysUserMapper.insert(newUser);

        // 5. 转成脱敏的 UserVO 返回给前端（不把密码字段传出去）
        return new UserVO(newUser.getId(), newUser.getUsername(), newUser.getNickname(), newUser.getRole());
    }

    @Override
    public UserVO login(LoginDTO loginDTO) {
        String username = loginDTO.getUsername().trim();

        // 1. 根据用户名查出用户信息
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        SysUser user = sysUserMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(400, "账号不存在，请先注册");
        }

        // 2. 检查账号是否被禁用
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "该账号已被禁用");
        }

        // 3. 比对明文密码是否一致
        if (!loginDTO.getPassword().equals(user.getPasswordHash())) {
            throw new BusinessException(400, "密码错误，请重新输入");
        }

        // 4. 校验前端选择的登录身份（普通读者 USER / 管理员 ADMIN）是否和数据库里的真实角色一致
        String selectedRole = loginDTO.getLoginRole();
        if (selectedRole == null || selectedRole.trim().isEmpty()) {
            selectedRole = "USER";
        }
        if (!selectedRole.trim().equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(403, "登录身份不匹配，请确认你选择的是读者还是管理员入口");
        }

        // 5. 登录通过，返回不含密码的 UserVO
        return new UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }
}
