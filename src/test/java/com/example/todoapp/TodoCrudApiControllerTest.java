package com.example.todoapp;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.example.todoapp.api.TodoCrudApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Transactional
class TodoCrudApiControllerTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean TodoService todoService;

    @Test
    void listEndpointReturnsTodosFromService() throws Exception {
        Todo todo = new Todo();
        todo.setId(12L);
        todo.setTitle("Write tests");
        todo.setCategory("work");
        todo.setPriority(1);
        todo.setCompleted(false);
        when(todoService.search("", "", "asc", null, null)).thenReturn(List.of(todo));

        mockMvc.perform(get("/api/todo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(12))
                .andExpect(jsonPath("$.data[0].title").value("Write tests"));

        verify(todoService).search("", "", "asc", null, null);
    }
}
