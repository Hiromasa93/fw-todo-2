package com.example.todoapp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

@MybatisTest
@Transactional
@Sql(statements = {
        "INSERT INTO todos (title, category, priority, completed) VALUES ('Buy milk', 'personal', 2, FALSE)",
        "INSERT INTO todos (title, category, priority, completed) VALUES ('Plan sprint', 'work', 1, TRUE)"
})
class TodoMapperTest {
    @Autowired TodoMapper todoMapper;

    @Test
    void searchFiltersByKeywordAndCompletionAndCountMatches() {
        List<Todo> todos = todoMapper.search("Buy", "", "asc", null, null, false, false);

        assertThat(todos).hasSize(1);
        assertThat(todos.get(0).getTitle()).isEqualTo("Buy milk");
        assertThat(todoMapper.count("", "", null, null, true, false)).isEqualTo(2);
    }
}
