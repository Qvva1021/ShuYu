package com.shuyu.books.service;

import com.shuyu.books.dto.BookshelfAddDTO;
import com.shuyu.books.dto.BookshelfUpdateDTO;
import com.shuyu.books.vo.BookshelfVO;

import java.util.List;

/**
 * 个人书架与阅读进度业务层接口（Service 接口层）。
 */
public interface BookshelfService {

    /**
     * 查询指定用户的个人书架列表（并拼装好对应的书名、作者等展示字段）。
     *
     * @param userId     当前登录用户的 ID
     * @param readStatus 可选阅读状态筛选：WANT（想读）/ READING（在读）/ FINISHED（已读），不传则查全部
     * @return List<BookshelfVO> 返回给前端渲染书架页面的视图对象列表
     */
    List<BookshelfVO> listMyBookshelf(Long userId, String readStatus);

    /**
     * 将一本经典图书加入个人书架（如果已经加入过则直接返回已有记录，不会重复添加）。
     *
     * @param addDTO 加入书架请求对象（包含 userId 和 bookId）
     * @return BookshelfVO 加入后的书架记录视图对象（含图书信息）
     */
    BookshelfVO addToBookshelf(BookshelfAddDTO addDTO);

    /**
     * 更新某本书的阅读状态与当前已读章节数，并自动计算阅读百分比。
     *
     * @param bookId    要更新进度的图书 ID
     * @param updateDTO 进度更新请求对象（包含 userId、目标阅读状态 readStatus、当前章节 currentChapter）
     * @return BookshelfVO 更新完成后的最新书架记录视图对象
     */
    BookshelfVO updateProgress(Long bookId, BookshelfUpdateDTO updateDTO);

    /**
     * 将某本书从个人书架中移出，并同步减少该书的加入书架人数（最低为 0）。
     *
     * @param userId 当前登录用户的 ID
     * @param bookId 要移出的图书 ID
     */
    void removeFromBookshelf(Long userId, Long bookId);
}
