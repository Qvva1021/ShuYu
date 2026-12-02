package com.shuyu.books.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuyu.books.entity.SysUser;

/**
 * 系统用户表持久层接口（Mapper 层）。
 * 继承 BaseMapper<SysUser> 后，直接获得增删改查方法，不需要自己写 SQL。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {
}
