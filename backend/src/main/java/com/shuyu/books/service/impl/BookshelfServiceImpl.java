package com.shuyu.books.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.shuyu.books.common.BusinessException;
import com.shuyu.books.dto.BookshelfAddDTO;
import com.shuyu.books.dto.BookshelfUpdateDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.entity.SysUser;
import com.shuyu.books.entity.UserBookshelf;
import com.shuyu.books.mapper.BookMapper;
import com.shuyu.books.mapper.SysUserMapper;
import com.shuyu.books.mapper.UserBookshelfMapper;
import com.shuyu.books.service.BookshelfService;
import com.shuyu.books.vo.BookshelfVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 个人书架与阅读进度业务层实现类。
 */
@Service // 交给 Spring 容器管理
public class BookshelfServiceImpl implements BookshelfService {

    /**
     * 合法的阅读状态集合：想读 / 在读 / 已读
     */
    private static final Set<String> VALID_STATUS = Set.of("WANT", "READING", "FINISHED");

    @Autowired
    private UserBookshelfMapper bookshelfMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Override
    public List<BookshelfVO> listMyBookshelf(Long userId, String readStatus) {
        if (userId == null) {
            throw new BusinessException(400, "请先登录后再查看个人书架");
        }

        // 1. 先按 user_id 查出该用户的所有书架记录（按更新时间倒序排）
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (readStatus != null && !readStatus.trim().isEmpty()) {
            wrapper.eq("read_status", readStatus.trim().toUpperCase());
        }
        wrapper.orderByDesc("updated_at").orderByDesc("id");

        List<UserBookshelf> shelfList = bookshelfMapper.selectList(wrapper);

        // 2. 用普通的 for 循环把每条书架记录对应的图书信息查出来，拼成前端需要的 BookshelfVO
        List<BookshelfVO> resultList = new ArrayList<>();
        for (UserBookshelf shelf : shelfList) {
            Book book = bookMapper.selectById(shelf.getBookId());
            if (book != null) {
                resultList.add(toBookshelfVO(shelf, book));
            }
        }
        return resultList;
    }

    @Override
    public BookshelfVO addToBookshelf(BookshelfAddDTO addDTO) {
        // 1. 确认用户和图书都真实存在
        SysUser user = sysUserMapper.selectById(addDTO.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在，请重新登录");
        }
        Book book = bookMapper.selectActiveById(addDTO.getBookId());
        if (book == null) {
            throw new BusinessException(404, "未找到该图书或图书已下架");
        }

        // 2. 查一下是否已经加入过书架，避免重复收藏
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", addDTO.getUserId()).eq("book_id", addDTO.getBookId());
        UserBookshelf existShelf = bookshelfMapper.selectOne(wrapper);
        if (existShelf != null) {
            // 已经在书架里了，直接返回原有记录（不重复加热度）
            return toBookshelfVO(existShelf, book);
        }

        // 3. 插入一条新的书架记录（默认状态：WANT 想读，进度：0 章，0.00%）
        LocalDateTime now = LocalDateTime.now();
        UserBookshelf newShelf = new UserBookshelf();
        newShelf.setUserId(addDTO.getUserId());
        newShelf.setBookId(addDTO.getBookId());
        newShelf.setReadStatus("WANT");
        newShelf.setCurrentChapter(0);
        newShelf.setProgressPercent(BigDecimal.ZERO);
        newShelf.setCreatedAt(now);
        newShelf.setUpdatedAt(now);
        bookshelfMapper.insert(newShelf);

        // 4. 把图书的加入书架人数（shelfCount）加 1 后更新回 book 表
        int oldCount = (book.getShelfCount() == null) ? 0 : book.getShelfCount();
        book.setShelfCount(oldCount + 1);
        bookMapper.updateById(book);

        return toBookshelfVO(newShelf, book);
    }

    @Override
    public BookshelfVO updateProgress(Long bookId, BookshelfUpdateDTO updateDTO) {
        // 1. 查找书架记录是否存在
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", updateDTO.getUserId()).eq("book_id", bookId);
        UserBookshelf shelf = bookshelfMapper.selectOne(wrapper);
        if (shelf == null) {
            throw new BusinessException(404, "你的书架中还没有这本书");
        }

        // 2. 查出图书信息，主要是为了拿到“总章节数 chapterCount”来算百分比
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException(404, "对应的图书信息不存在");
        }

        // 3. 处理并校验阅读状态（如果前端没传，就沿用原来的状态）
        String targetStatus = shelf.getReadStatus();
        if (updateDTO.getReadStatus() != null && !updateDTO.getReadStatus().trim().isEmpty()) {
            String upperStatus = updateDTO.getReadStatus().trim().toUpperCase();
            if (!VALID_STATUS.contains(upperStatus)) {
                throw new BusinessException(400, "阅读状态只能是 WANT、READING 或 FINISHED");
            }
            targetStatus = upperStatus;
        }

        // 4. 处理当前已读章节数（不能小于 0；如果大于总章节数，自动封顶为总章节数）
        int totalChapters = (book.getChapterCount() == null) ? 0 : book.getChapterCount();
        int currentChapter = (updateDTO.getCurrentChapter() == null)
                ? shelf.getCurrentChapter()
                : updateDTO.getCurrentChapter();
        if (currentChapter < 0) {
            currentChapter = 0;
        }
        if (totalChapters > 0 && currentChapter > totalChapters) {
            currentChapter = totalChapters;
        }

        // 5. 计算阅读百分比（保留两位小数），特别注意兼容总章节为 0 的情况，防止除以 0 报错
        BigDecimal percent;
        if ("FINISHED".equals(targetStatus)) {
            // 如果直接点“已读”，进度直接记为 100.00%
            percent = BigDecimal.valueOf(100.00);
            if (totalChapters > 0) {
                currentChapter = totalChapters;
            }
        } else if (totalChapters <= 0) {
            // 总章节为 0 时不能做除法，直接记为 0.00%
            percent = BigDecimal.ZERO;
        } else {
            // 最普通的算术：当前章节 * 100 / 总章节，并四舍五入保留 2 位小数
            double rawPercent = (currentChapter * 100.0) / totalChapters;
            double rounded = Math.round(rawPercent * 100.0) / 100.0;
            percent = BigDecimal.valueOf(rounded);
        }

        // 6. 保存更新到数据库
        shelf.setReadStatus(targetStatus);
        shelf.setCurrentChapter(currentChapter);
        shelf.setProgressPercent(percent);
        shelf.setUpdatedAt(LocalDateTime.now());
        bookshelfMapper.updateById(shelf);

        return toBookshelfVO(shelf, book);
    }

    @Override
    public void removeFromBookshelf(Long userId, Long bookId) {
        if (userId == null) {
            throw new BusinessException(400, "用户 ID 不能为空");
        }

        // 1. 先找到这条书架记录
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("book_id", bookId);
        UserBookshelf shelf = bookshelfMapper.selectOne(wrapper);
        if (shelf == null) {
            throw new BusinessException(404, "书架中没有这本书，无需移出");
        }

        // 2. 删除书架记录
        bookshelfMapper.deleteById(shelf.getId());

        // 3. 把图书的加入书架人数（shelfCount）减 1（最低减到 0，不能成负数）
        Book book = bookMapper.selectById(bookId);
        if (book != null) {
            int oldCount = (book.getShelfCount() == null) ? 0 : book.getShelfCount();
            book.setShelfCount(Math.max(0, oldCount - 1));
            bookMapper.updateById(book);
        }
    }

    /**
     * 辅助方法：把 UserBookshelf 实体和 Book 实体拼装成返回给前端的 BookshelfVO。
     */
    private BookshelfVO toBookshelfVO(UserBookshelf shelf, Book book) {
        BookshelfVO vo = new BookshelfVO();
        vo.setId(shelf.getId());
        vo.setUserId(shelf.getUserId());
        vo.setBookId(shelf.getBookId());
        vo.setTitle(book.getTitle());
        vo.setAuthor(book.getAuthor());
        vo.setDynasty(book.getDynasty());
        vo.setChapterUnit(book.getChapterUnit());
        vo.setChapterCount(book.getChapterCount());
        vo.setWordCount(book.getWordCount());
        vo.setSourceUrl(book.getSourceUrl());
        vo.setReadStatus(shelf.getReadStatus());
        vo.setCurrentChapter(shelf.getCurrentChapter());
        vo.setProgressPercent(shelf.getProgressPercent());
        vo.setUpdatedAt(shelf.getUpdatedAt());
        return vo;
    }
}
