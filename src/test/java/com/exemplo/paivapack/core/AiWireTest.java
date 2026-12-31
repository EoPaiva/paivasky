package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.AiWire.Answer;
import com.exemplo.paivapack.core.AiWire.Call;
import com.exemplo.paivapack.core.AiWire.End;
import com.exemplo.paivapack.core.AiWire.Kind;
import com.exemplo.paivapack.core.AiWire.Reader;
import com.exemplo.paivapack.core.AiWire.Site;
import com.exemplo.paivapack.core.AiWire.Trouble;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AiWireTest {
    private static final String KEY = "chave-de-mentira";

    private static JsonObject json(String text) { return JsonParser.parseString(text).getAsJsonObject(); }

    private static Reader read(Kind kind, String... events) {
        Reader r = new Reader(kind);
        for (String e : events) {
            r.line("event: x");
            r.line("data: " + e);
            r.line("");
        }
        r.close();
        return r;
    }

    private static AiWire.Request ask(Site site, JsonArray history) {
        return AiWire.chat(site, site == Site.CUSTOM ? "http://localhost:11434/v1" : site.base, "modelo-1", KEY, "seja breve", history, AiTools.ALL, 1234);
    }

    @ParameterizedTest
    @EnumSource(Site.class)
    void theKeyGoesOnlyInTheHeader(Site site) {
        JsonArray history = new JsonArray();
        AiWire.ask(site.kind, history, "oi");
        var r = ask(site, history);
        assertFalse(r.url().contains(KEY) || r.body().contains(KEY) || r.toString().contains(KEY));
        assertEquals(1, r.headers().values().stream().filter(v -> v.contains(KEY)).count());
        assertTrue(r.url().startsWith("https://") || site == Site.CUSTOM);
        assertTrue(r.body().contains("seja breve") && r.body().contains("\"oi\"") && r.body().contains("1234"));
        for (var t : AiTools.ALL) assertTrue(r.body().contains(t.name()));
        assertTrue(AiWire.chat(site, "https://x.y", "m", "", "s", history, AiTools.ALL, 1).headers().values().stream().noneMatch(v -> v.startsWith("Bearer")), "sem chave não há cabeçalho");
    }

    @Test
    void claude() {
        Reader r = read(Kind.CLAUDE,
                "{\"type\":\"message_start\",\"message\":{\"usage\":{\"input_tokens\":10,\"cache_read_input_tokens\":90,\"output_tokens\":1}}}",
                "{\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"thinking\",\"thinking\":\"\",\"signature\":\"\"}}",
                "{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"signature_delta\",\"signature\":\"abc\"}}",
                "{\"type\":\"content_block_stop\",\"index\":0}",
                "{\"type\":\"ping\"}",
                "{\"type\":\"content_block_start\",\"index\":1,\"content_block\":{\"type\":\"text\",\"text\":\"\"}}",
                "{\"type\":\"content_block_delta\",\"index\":1,\"delta\":{\"type\":\"text_delta\",\"text\":\"Vou \"}}",
                "{\"type\":\"content_block_delta\",\"index\":1,\"delta\":{\"type\":\"text_delta\",\"text\":\"ver\"}}",
                "{\"type\":\"content_block_stop\",\"index\":1}",
                "{\"type\":\"content_block_start\",\"index\":2,\"content_block\":{\"type\":\"tool_use\",\"id\":\"t1\",\"name\":\"getSafariSummary\",\"input\":{}}}",
                "{\"type\":\"content_block_stop\",\"index\":2}",
                "{\"type\":\"content_block_start\",\"index\":3,\"content_block\":{\"type\":\"tool_use\",\"id\":\"t2\",\"name\":\"explainRoute\",\"input\":{}}}",
                "{\"type\":\"content_block_delta\",\"index\":3,\"delta\":{\"type\":\"input_json_delta\",\"partial_json\":\"{\\\"shard\\\":\\\"Gro\"}}",
                "{\"type\":\"content_block_delta\",\"index\":3,\"delta\":{\"type\":\"input_json_delta\",\"partial_json\":\"ve\\\",\\\"count\\\":3}\"}}",
                "{\"type\":\"content_block_stop\",\"index\":3}",
                "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"tool_use\"},\"usage\":{\"output_tokens\":42}}",
                "{\"type\":\"message_stop\"}");
        assertEquals("Vou ver", r.said());
        assertEquals(End.TOOLS, r.end());
        assertEquals(100, r.in);
        assertEquals(42, r.out);
        assertEquals(List.of(new Call("t1", "getSafariSummary", new JsonObject()), new Call("t2", "explainRoute", json("{\"shard\":\"Grove\",\"count\":3}"))), r.calls());
        JsonArray history = new JsonArray();
        AiWire.ask(Kind.CLAUDE, history, "oi");
        assertTrue(r.keep(history));
        AiWire.results(Kind.CLAUDE, history, List.of(new Answer(r.calls().get(0), json("{\"a\":1}"), false), new Answer(r.calls().get(1), json("{\"error\":\"x\"}"), true)));
        assertEquals("[{\"role\":\"user\",\"content\":\"oi\"},{\"role\":\"assistant\",\"content\":[{\"type\":\"thinking\",\"thinking\":\"\",\"signature\":\"abc\"},{\"type\":\"text\",\"text\":\"Vou ver\"},"
                + "{\"type\":\"tool_use\",\"id\":\"t1\",\"name\":\"getSafariSummary\",\"input\":{}},{\"type\":\"tool_use\",\"id\":\"t2\",\"name\":\"explainRoute\",\"input\":{\"shard\":\"Grove\",\"count\":3}}]},"
                + "{\"role\":\"user\",\"content\":[{\"type\":\"tool_result\",\"tool_use_id\":\"t1\",\"content\":\"{\\\"a\\\":1}\"},{\"type\":\"tool_result\",\"tool_use_id\":\"t2\",\"content\":\"{\\\"error\\\":\\\"x\\\"}\",\"is_error\":true}]}]", history.toString());
        assertEquals("2026-10-21", ask(Site.CLAUDE, history).headers().get("anthropic-version"));
    }

    @Test
    void chat() {
        Reader r = read(Kind.CHAT, "{\"choices\":[{\"delta\":{\"role\":\"assistant\",\"content\":\"\",\"reasoning_content\":\"pensa\"}}]}",
                "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"explainRoute\",\"arguments\":\"\"}}]}}]}",
                "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"{\\\"shard\\\":\\\"Grove\\\",\"}}]}}]}",
                "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"\\\"count\\\":3}\"}}]}}]}",
                "{\"choices\":[{\"delta\":{},\"finish_reason\":\"tool_calls\"}]}", "{\"choices\":[],\"usage\":{\"prompt_tokens\":7,\"completion_tokens\":5}}", "[DONE]");
        assertEquals(End.TOOLS, r.end());
        assertEquals(List.of(new Call("c1", "explainRoute", json("{\"shard\":\"Grove\",\"count\":3}"))), r.calls());
        assertEquals(12, r.in + r.out);
        JsonArray history = new JsonArray();
        assertTrue(r.keep(history));
        AiWire.results(Kind.CHAT, history, List.of(new Answer(r.calls().getFirst(), json("{\"a\":1}"), false)));
        assertEquals("{\"name\":\"explainRoute\",\"arguments\":\"{\\\"shard\\\":\\\"Grove\\\",\\\"count\\\":3}\"}", history.get(0).getAsJsonObject().getAsJsonArray("tool_calls").get(0).getAsJsonObject().get("function").toString());
        Reader said = read(Kind.CHAT, "{\"choices\":[{\"delta\":{\"content\":\"Oi, \"}}]}", "{\"choices\":[{\"delta\":{\"content\":\"Ana\"},\"finish_reason\":\"stop\"}]}", "[DONE]");
        assertEquals("Oi, Ana", said.said());
        assertEquals(End.DONE, said.end());
        assertEquals("pensa", history.get(0).getAsJsonObject().get("reasoning_content").getAsString(), "o DeepSeek exige isto de volta");
        assertEquals("{\"role\":\"tool\",\"content\":\"{\\\"a\\\":1}\",\"tool_call_id\":\"c1\"}", history.get(1).toString());
        // Alguns servidores locais dizem que acabou mesmo quando pedem uma consulta
        assertEquals(End.TOOLS, read(Kind.CHAT, "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"id\":\"a\",\"function\":{\"name\":\"x\",\"arguments\":\"{}\"}}]},\"finish_reason\":\"stop\"}]}").end());
        assertTrue(ask(Site.GROQ, history).body().contains("\"max_completion_tokens\":1234") && ask(Site.DEEPSEEK, history).body().contains("\"max_tokens\":1234"));
    }

    @Test
    void responses() {
        Reader r = read(Kind.RESPONSES, "{\"type\":\"response.created\",\"response\":{\"usage\":null,\"error\":null}}", "{\"type\":\"response.output_text.delta\",\"delta\":\"Oi\"}",
                "{\"type\":\"response.output_item.done\",\"item\":{\"type\":\"reasoning\",\"id\":\"rs\",\"encrypted_content\":\"zz\",\"summary\":[]}}",
                "{\"type\":\"response.output_item.done\",\"item\":{\"type\":\"function_call\",\"id\":\"fc\",\"call_id\":\"c9\",\"name\":\"getSafariSummary\",\"arguments\":\"{}\"}}",
                "{\"type\":\"response.completed\",\"response\":{\"error\":null,\"usage\":{\"input_tokens\":3,\"output_tokens\":4}}}");
        assertEquals("Oi", r.said());
        assertEquals(End.TOOLS, r.end());
        assertEquals("c9", r.calls().getFirst().id());
        JsonArray history = new JsonArray();
        assertTrue(r.keep(history));
        AiWire.results(Kind.RESPONSES, history, List.of(new Answer(r.calls().getFirst(), json("{}"), false)));
        assertEquals(3, history.size());
        assertTrue(history.get(0).toString().contains("zz"));
        assertEquals("{\"type\":\"function_call_output\",\"call_id\":\"c9\",\"output\":\"{}\"}", history.get(2).toString());
        assertFalse(json(ask(Site.OPENAI, history).body()).get("store").getAsBoolean());
        assertEquals(End.LENGTH, read(Kind.RESPONSES, "{\"type\":\"response.incomplete\",\"response\":{\"incomplete_details\":{\"reason\":\"max_output_tokens\"}}}").end());
        Reader bad = read(Kind.RESPONSES, "{\"type\":\"response.failed\",\"response\":{\"error\":{\"code\":\"insufficient_quota\",\"message\":\"x\"}}}");
        assertEquals(Trouble.MONEY, bad.trouble());
    }

    @Test
    void gemini() {
        Reader r = read(Kind.GEMINI, "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"segredo\",\"thought\":true},{\"text\":\"Oi\"}]}}],\"usageMetadata\":{\"promptTokenCount\":5}}",
                "{\"candidates\":[{\"content\":{\"parts\":[{\"functionCall\":{\"name\":\"getSafariSummary\",\"args\":{}},\"thoughtSignature\":\"sig\"}]},\"finishReason\":\"STOP\"}],\"usageMetadata\":{\"promptTokenCount\":5,\"candidatesTokenCount\":6,\"thoughtsTokenCount\":2}}");
        assertEquals("Oi", r.said());
        assertEquals(End.TOOLS, r.end());
        assertEquals(13, r.in + r.out);
        JsonArray history = new JsonArray();
        AiWire.ask(Kind.GEMINI, history, "oi");
        assertTrue(r.keep(history));
        AiWire.results(Kind.GEMINI, history, List.of(new Answer(r.calls().getFirst(), json("{\"a\":1}"), false)));
        assertTrue(history.get(1).toString().contains("sig"), "a assinatura volta junto");
        assertEquals("{\"role\":\"user\",\"parts\":[{\"functionResponse\":{\"name\":\"getSafariSummary\",\"response\":{\"a\":1}}}]}", history.get(2).toString());
        assertEquals(End.REFUSED, read(Kind.GEMINI, "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}").end());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aBrokenAnswerIsNeverTakenAsWhole(Kind kind) {
        assertNull(read(kind).end());
        assertFalse(read(kind).keep(new JsonArray()));
        assertEquals(End.FAILED, read(kind, "{isto não é json").end());
        assertEquals(End.FAILED, read(kind, "[1]").end());
        assertEquals(End.FAILED, read(kind, "{\"error\":{\"type\":\"overloaded_error\",\"message\":\"x\"}}").end());
        Reader huge = new Reader(kind);
        String line = "x".repeat(1_000_000);
        boolean more = true;
        for (int i = 0; i < 6 && more; i++) more = huge.line(line);
        assertFalse(more, "uma resposta sem fim é cortada");
    }

    @Test
    void halfAnswer() {
        Reader r = read(Kind.CLAUDE, "{\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"text\",\"text\":\"\"}}", "{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"Met\"}}");
        assertEquals("Met", r.said());
        assertNull(r.end());
    }

    @Test
    void troubles() {
        assertEquals(Trouble.KEY, AiWire.trouble(401, "{\"error\":{\"message\":\"Incorrect API key provided: sk-abc\"}}"));
        assertEquals(Trouble.KEY, AiWire.trouble(400, "{\"error\":{\"status\":\"INVALID_ARGUMENT\",\"details\":[{\"reason\":\"API_KEY_INVALID\"}]}}"));
        assertEquals(Trouble.MONEY, AiWire.trouble(429, "{\"error\":{\"code\":\"insufficient_quota\"}}"));
        assertEquals(Trouble.MONEY, AiWire.trouble(402, "x"));
        assertEquals(Trouble.BUSY, AiWire.trouble(429, "{}"));
        assertEquals(Trouble.BUSY, AiWire.trouble(529, null));
        assertEquals(Trouble.MODEL, AiWire.trouble(404, "<html>"));
        assertEquals(Trouble.DENIED, AiWire.trouble(403, "[{\"error\":{\"code\":403}}]"));
        assertEquals(Trouble.MOVED, AiWire.trouble(302, ""));
        assertEquals(Trouble.SERVER, AiWire.trouble(500, ""));
        assertEquals(Trouble.BAD, AiWire.trouble(400, "{\"error\":\"texto\"}"));
        assertEquals(Trouble.BIG, AiWire.trouble(400, "{\"error\":{\"code\":\"context_length_exceeded\"}}"));
    }

    @Test
    void addresses() {
        assertEquals("https://meu.site/v1", AiWire.address(" https://Meu.site/v1/ "));
        assertEquals("http://localhost:11434/v1", AiWire.address("http://localhost:11434/v1"));
        assertEquals("http://127.0.0.1:1234", AiWire.address("http://127.0.0.1:1234"));
        for (String bad : new String[] {"", "meu.site", "http://meu.site/v1", "http://localhost.evil.com", "https://user:senha@x.y", "https://x.y/?a=1", "https://x.y/#a", "ftp://x.y", "file:///c:/x", "https://", "https://x y"})
            assertNull(AiWire.address(bad), bad);
        assertEquals("https://x.y:443", AiWire.origin("https://x.y/v1"));
        assertNotEquals(AiWire.origin("https://x.y/v1"), AiWire.origin("https://x.y:8443/v1"));
        assertFalse(AiWire.key("a b") || AiWire.key("") || AiWire.key("a\nb") || AiWire.key("é"));
        assertTrue(AiWire.model("~anthropic/claude-sonnet-latest") && AiWire.model("llama3.2:3b"));
        assertFalse(AiWire.model("../x") || AiWire.model("a b") || AiWire.model("a?key=1") || AiWire.model("a/../b"));
    }

    @Test
    void modelLists() {
        assertEquals(List.of("gpt-6-luna"), AiWire.models(Site.OPENAI, "{\"data\":[{\"id\":\"gpt-6-luna\"},{\"id\":\"gpt-4o-audio-preview\"},{\"id\":\"text-embedding-3\"}]}"));
        assertEquals(List.of("gemini-x"), AiWire.models(Site.GEMINI, "{\"models\":[{\"name\":\"models/gemini-x\",\"supportedGenerationMethods\":[\"generateContent\"]},{\"name\":\"models/embed\",\"supportedGenerationMethods\":[\"embedContent\"]}]}"));
        assertNull(AiWire.models(Site.CLAUDE, "<html>"));
    }

    @Test
    void toolsRefuseWhatTheyDoNotKnow() {
        assertNull(AiTools.wrong(new Call("", "planBudget", json("{\"goal\":\"fig\",\"budget\":15000000}"))));
        assertNull(AiTools.wrong(new Call("", "getSafariSummary", new JsonObject())));
        for (String bad : new String[] {"{}", "{\"goal\":\"fig\"}", "{\"goal\":\"inventado\",\"budget\":1}", "{\"goal\":\"fig\",\"budget\":-1}", "{\"goal\":\"fig\",\"budget\":1.5}", "{\"goal\":\"fig\",\"budget\":\"1\"}",
                "{\"goal\":\"fig\",\"budget\":1e18}", "{\"goal\":\"fig\",\"budget\":1,\"fuse\":1}", "{\"goal\":\"fig\",\"budget\":1,\"comprar\":true}", "{\"goal\":[\"fig\"],\"budget\":1}"})
            assertNotNull(AiTools.wrong(new Call("", "planBudget", json(bad))), bad);
        assertNotNull(AiTools.wrong(new Call("", "planBudget", null)));
        assertNotNull(AiTools.wrong(new Call("", "runCommand", new JsonObject())));
        assertNotNull(AiTools.wrong(new Call("", "explainRoute", json("{\"shard\":\"" + "x".repeat(61) + "\",\"count\":1}"))));
    }

    @Test
    void theKeyNeverFollowsARedirect() throws Exception {
        AtomicInteger stolen = new AtomicInteger();
        HttpServer other = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0), first = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        other.createContext("/", x -> {
            stolen.incrementAndGet();
            x.sendResponseHeaders(200, -1);
            x.close();
        });
        first.createContext("/", x -> {
            x.getResponseHeaders().add("Location", "http://127.0.0.1:" + other.getAddress().getPort() + "/");
            x.sendResponseHeaders(307, -1);
            x.close();
        });
        other.start();
        first.start();
        try {
            var a = Web.direct("http://127.0.0.1:" + first.getAddress().getPort() + "/v1/models", Map.of("Authorization", "Bearer " + KEY), null, 5);
            a.body().close();
            assertEquals(307, a.statusCode());
            assertEquals(0, stolen.get());
        } finally {
            other.stop(0);
            first.stop(0);
        }
    }

    @ParameterizedTest
    @EnumSource(Site.class)
    void theAnswerComesInPiecesAndEachToolIsDescribed(Site site) {
        JsonArray history = new JsonArray();
        AiWire.ask(site.kind, history, "oi");
        var r = ask(site, history);
        JsonObject body = json(r.body());
        if (site.kind == Kind.GEMINI) assertTrue(r.url().endsWith(":streamGenerateContent?alt=sse"));
        else assertTrue(body.get("stream").getAsBoolean());
        if (r.url().endsWith("/chat/completions")) assertTrue(body.getAsJsonObject("stream_options").get("include_usage").getAsBoolean(), "sem isto não se sabe quanto gastou");
        for (var t : AiTools.ALL) assertTrue(r.body().contains(t.schema().toString()) && r.body().contains(new com.google.gson.JsonPrimitive(t.description()).toString()), t.name());
    }
}
