package com.shuyu.books.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.shuyu.books.entity.Book;
import com.shuyu.books.entity.SysUser;
import com.shuyu.books.entity.UserBookshelf;
import com.shuyu.books.mapper.BookMapper;
import com.shuyu.books.mapper.SysUserMapper;
import com.shuyu.books.mapper.UserBookshelfMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 默认测试数据初始化器。
 * 实现 CommandLineRunner 接口后，Spring Boot 项目一启动完成，就会自动执行一次 run() 方法。
 * 作用：保证数据库里默认有演示账号（admin / reader）和少量书架热度数据，开箱就能直接演示。
 */
@Component // 交给 Spring 容器管理，启动时自动生效
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private UserBookshelfMapper bookshelfMapper;

    @Override
    public void run(String... args) {
        // 1. 初始化管理员账号（账号 admin / 密码 123456）和普通读者账号（账号 reader / 密码 123456）
        initUserIfAbsent("admin", "123456", "书屿管理员", "ADMIN");
        SysUser reader = initUserIfAbsent("reader", "123456", "书屿读者", "USER");

        // 2. 如果书架表还是空的，就给默认读者加 3 本经典书，并给几部名著设置初始热度，方便展示排行榜
        Long shelfTotal = bookshelfMapper.selectCount(new QueryWrapper<>());
        if (shelfTotal != null && shelfTotal == 0 && reader != null) {
            initSampleBookshelfAndPopularity(reader.getId());
        }
    }

    /**
     * 如果指定用户名还不存在，就自动插入一条测试用户记录。
     */
    private SysUser initUserIfAbsent(String username, String password, String nickname, String role) {
        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        SysUser exist = sysUserMapper.selectOne(wrapper);
        if (exist != null) {
            return exist;
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(password); // 本阶段直接存明文密码
        user.setNickname(nickname);
        user.setRole(role);
        user.setStatus(1);
        sysUserMapper.insert(user);
        return user;
    }

    /**
     * 给几部常见名著设置初始书架热度，并为默认读者插入 3 条示例书架记录。
     */
    private void initSampleBookshelfAndPopularity(Long readerId) {
        // 用 Map 存一下“示例书名 -> 初始热度值”，覆盖不同朝代方便首页展示
        Map<String, Integer> samplePopularity = new LinkedHashMap<>();
        samplePopularity.put("红楼梦", 128);
        samplePopularity.put("三国演义", 115);
        samplePopularity.put("西游记", 108);
        samplePopularity.put("水浒传", 96);
        samplePopularity.put("唐诗三百首", 89);
        samplePopularity.put("史记", 82);
        samplePopularity.put("聊斋志异", 75);
        samplePopularity.put("世说新语", 64);

        int addedCount = 0;
        for (Map.Entry<String, Integer> entry : samplePopularity.entrySet()) {
            QueryWrapper<Book> bookWrapper = new QueryWrapper<>();
            bookWrapper.eq("title", entry.getKey()).eq("status", 1).last("LIMIT 1");
            Book book = bookMapper.selectOne(bookWrapper);
            if (book == null) {
                continue;
            }

            // 如果这本书当前热度还是 0，就帮它设置一个初始展示热度
            if (book.getShelfCount() == null || book.getShelfCount() == 0) {
                book.setShelfCount(entry.getValue());
                bookMapper.updateById(book);
            }

            // 把前 3 本加进默认读者 reader 的书架里，分别演示“在读 / 想读 / 已读”
            if (addedCount < 3) {
                UserBookshelf shelf = new UserBookshelf();
                shelf.setUserId(readerId);
                shelf.setBookId(book.getId());
                if (addedCount == 0) {
                    int total = book.getChapterCount() == null ? 0 : book.getChapterCount();
                    int readChapter = total > 10 ? 12 : total;
                    shelf.setReadStatus("READING");
                    shelf.setCurrentChapter(readChapter);
                    double pct = total > 0 ? Math.round((readChapter * 100.0 / total) * 100.0) / 100.0 : 0.0;
                    shelf.setProgressPercent(BigDecimal.valueOf(pct));
                } else if (addedCount == 1) {
                    shelf.setReadStatus("WANT");
                    shelf.setCurrentChapter(0);
                    shelf.setProgressPercent(BigDecimal.ZERO);
                } else {
                    int total = book.getChapterCount() == null ? 0 : book.getChapterCount();
                    shelf.setReadStatus("FINISHED");
                    shelf.setCurrentChapter(total);
                    shelf.setProgressPercent(BigDecimal.valueOf(100.00));
                }
                shelf.setCreatedAt(LocalDateTime.now());
                shelf.setUpdatedAt(LocalDateTime.now());
                bookshelfMapper.insert(shelf);
                addedCount++;
            }
        }
    }
}
