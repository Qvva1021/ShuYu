package com.shuyu.books.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuyu.books.entity.UserBookshelf;

/**
 * 个人书架表持久层接口（Mapper 层）。
 * 继承 BaseMapper<UserBookshelf> 后，直接获得增删改查方法，不需要自己写 SQL。
 */
public interface UserBookshelfMapper extends BaseMapper<UserBookshelf> {
}
