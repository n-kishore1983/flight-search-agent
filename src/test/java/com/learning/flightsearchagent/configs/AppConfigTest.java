package com.learning.flightsearchagent.configs;

import com.learning.flightsearchagent.services.SearchTools;
import io.a2a.server.agentexecution.AgentExecutor;
import io.a2a.server.agentexecution.RequestContext;
import io.a2a.spec.Message;
import io.a2a.spec.TextPart;
import org.junit.jupiter.api.Test;
import org.springaicommunity.a2a.server.executor.ChatClientExecutorHandler;
import org.springaicommunity.a2a.server.executor.DefaultAgentExecutor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientBuilderCustomizer;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTest {

    private final AppConfig config = new AppConfig();

    @Test
    void createsOpenAiEmbeddingModel() {
        EmbeddingModel model = config.embeddingModelOpenAi("test-key", "text-embedding-3-small");

        assertThat(model).isInstanceOf(OpenAiEmbeddingModel.class);
    }

    @Test
    void buildsChatClientFromBuilder() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        when(builder.build()).thenReturn(chatClient);

        assertThat(config.chatClient(builder)).isSameAs(chatClient);
    }

    @Test
    void customizerRegistersSystemPromptAndSearchTools() {
        SearchTools searchTools = new SearchTools();
        ChatClient.Builder builder = mock(ChatClient.Builder.class, RETURNS_SELF);

        ChatClientBuilderCustomizer customizer = config.addSearchTools(searchTools);
        customizer.customize(builder);

        verify(builder).defaultSystem(anyString());
        verify(builder).defaultTools(any(ToolCallback[].class));
    }

    @Test
    void agentExecutorSendsUserTextToChatClient() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().user("Find flights from DFW to ORD").call().content())
                .thenReturn("Here are your flights");

        AgentExecutor executor = config.agentExecutor(chatClient);
        assertThat(executor).isInstanceOf(DefaultAgentExecutor.class);

        RequestContext context = mock(RequestContext.class);
        when(context.getMessage()).thenReturn(new Message.Builder()
                .role(Message.Role.USER)
                .messageId("message-1")
                .parts(new TextPart("Find flights from DFW to ORD"))
                .build());

        ChatClientExecutorHandler handler =
                (ChatClientExecutorHandler) ReflectionTestUtils.getField(executor, "chatClientExecutorHandler");

        assertThat(handler.execute(chatClient, context)).isEqualTo("Here are your flights");
    }
}
