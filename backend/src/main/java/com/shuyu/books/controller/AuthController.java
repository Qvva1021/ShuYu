package com.shuyu.books.controller;

import com.shuyu.books.common.Result;
import com.shuyu.books.dto.LoginDTO;
import com.shuyu.books.dto.RegisterDTO;
import com.shuyu.books.service.AuthService;
import com.shuyu.books.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户注册与登录控制器（Controller 层）。
 */
@Tag(name = "03. 用户注册与登录", description = "提供普通读者注册与读者/管理员身份登录接口")
@RestController
@RequestMapping("/api/auth") // 统一接口前缀：/api/auth
public class AuthController {

    @Autowired
    private AuthService authService;

    @Operation(summary = "普通读者注册", description = "校验用户名唯一性后创建普通读者账号（USER）")
    @PostMapping("/register") // 完整路径：POST /api/auth/register
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO registerDTO) {
        // @Valid 会自动校验 RegisterDTO 里的 @NotBlank 注解；@RequestBody 表示从请求体 JSON 读取参数
        UserVO userVO = authService.register(registerDTO);
        return Result.ok("注册成功", userVO);
    }

    @Operation(summary = "用户登录", description = "核对账号、密码以及选择的登录身份（USER 或 ADMIN）")
    @PostMapping("/login") // 完整路径：POST /api/auth/login
    public Result<UserVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        UserVO userVO = authService.login(loginDTO);
        return Result.ok("登录成功", userVO);
    }
}
