package ru.mobbattle.ai;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenAiCompatibleJudgeTest {
    @Test
    void parsesMultipleKeysAndRemovesDuplicates() {
        assertEquals(List.of("key-one", "key-two", "key-three"),
                OpenAiCompatibleJudge.loadApiKeys(" key-one ;\nkey-two\r\nkey-one; key-three ", null));
    }

    @Test
    void keepsLegacySingleKeyCompatibility() {
        assertEquals(List.of("legacy-key"), OpenAiCompatibleJudge.loadApiKeys(" ; ", " legacy-key "));
        assertEquals(List.of(), OpenAiCompatibleJudge.loadApiKeys(null, "  "));
    }

    @Test
    void extractsAssistantContentFromValidOpenAiCompatibleResponse() {
        assertEquals("{\"text\":\"ok\"}", OpenAiCompatibleJudge.extractAssistantContent(
                "{\"choices\":[{\"message\":{\"content\":\"{\\\"text\\\":\\\"ok\\\"}\"}}]}"));
    }

    @Test
    void rejectsMalformedSuccessfulHttpResponseWithoutTreatingItAsKeyFailure() {
        assertThrows(RuntimeException.class, () -> OpenAiCompatibleJudge.extractAssistantContent("not-json"));
        assertThrows(IllegalArgumentException.class, () ->
                OpenAiCompatibleJudge.extractAssistantContent("{\"choices\":[]}"));
        assertThrows(IllegalArgumentException.class, () ->
                OpenAiCompatibleJudge.extractAssistantContent("{\"choices\":[{\"message\":{}}]}"));
    }

    @Test
    void retriesOnlyTransientOrCredentialRelatedHttpStatuses() {
        assertTrue(OpenAiCompatibleJudge.isRetryableStatus(401));
        assertTrue(OpenAiCompatibleJudge.isRetryableStatus(403));
        assertTrue(OpenAiCompatibleJudge.isRetryableStatus(408));
        assertTrue(OpenAiCompatibleJudge.isRetryableStatus(429));
        assertTrue(OpenAiCompatibleJudge.isRetryableStatus(503));
        assertFalse(OpenAiCompatibleJudge.isRetryableStatus(400));
        assertFalse(OpenAiCompatibleJudge.isRetryableStatus(404));
    }

    @Test
    void strictJudgeParserRejectsPlainTextInsteadOfReturningAnEmptyScoreObject() {
        assertThrows(IllegalArgumentException.class,
                () -> OpenAiCompatibleJudge.parseStrictObject("Модель вернула обычный текст"));
    }

    @Test
    void responseBodyIsReadOnlyUpToConfiguredByteLimit() throws Exception {
        assertEquals("ok", OpenAiCompatibleJudge.readBoundedBody(
                new ByteArrayInputStream("ok".getBytes(StandardCharsets.UTF_8)), 2));
        assertThrows(IOException.class, () -> OpenAiCompatibleJudge.readBoundedBody(
                new ByteArrayInputStream("too long".getBytes(StandardCharsets.UTF_8)), 2));
    }

    @Test
    void strictJudgeParserAcceptsJsonWrappedInMarkdownFence() {
        assertEquals(42, OpenAiCompatibleJudge.parseStrictObject("```json\n{\"coldness\":42}\n```")
                .get("coldness").getAsInt());
    }
}
