package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** A conversa com um modelo de linguagem no formato de cada serviço: monta os pedidos e lê as respostas. Não abre rede nem guarda chave. */
public final class AiWire {
    /** O jeito de conversar. */
    public enum Kind { RESPONSES, CHAT, GEMINI, CLAUDE }

    /** Os serviços. O endereço é sempre o do próprio serviço: nada passa pelo PaivaSky. */
    public enum Site {
        OPENAI("OpenAI", "modelos GPT", "GPT models", Kind.RESPONSES, "https://api.openai.com/v1", ""),
        GEMINI("Google Gemini", "Google AI Studio", "Google AI Studio", Kind.GEMINI, "https://generativelanguage.googleapis.com/v1beta", ""),
        CLAUDE("Anthropic", "modelos Claude", "Claude models", Kind.CLAUDE, "https://api.anthropic.com/v1", "claude-opus-5-6"),
        OPENROUTER("OpenRouter", "vários modelos em uma conta", "many models in one account", Kind.CHAT, "https://openrouter.ai/api/v1", ""),
        DEEPSEEK("DeepSeek", "modelos DeepSeek", "DeepSeek models", Kind.CHAT, "https://api.deepseek.com", ""),
        GROQ("Groq", "modelos abertos, rápidos", "fast open models", Kind.CHAT, "https://api.groq.com/openai/v1", ""),
        CUSTOM("Outro ou local", "Ollama, LM Studio e parecidos", "Ollama, LM Studio and similar", Kind.CHAT, "", "");

        public final String label, pt, en, base, model;
        public final Kind kind;

        Site(String label, String pt, String en, Kind kind, String base, String model) {
            this.label = label;
            this.pt = pt;
            this.en = en;
            this.kind = kind;
            this.base = base;
            this.model = model;
        }

        public String shown() { return this == CUSTOM ? Words.t(label, "Other or local") : label; }

        public static Site named(String name) {
            for (Site s : values()) if (s.name().equalsIgnoreCase(name)) return s;
            return OPENAI;
        }
    }

    public record Tool(String name, String description, JsonObject schema) { }

    /** Uma consulta pedida pelo modelo. @param input nulo se o que ele mandou não é JSON */
    public record Call(String id, String name, JsonObject input) { }

    public record Answer(Call call, JsonObject result, boolean failed) { }

    /** @param body nulo para só ler */
    public record Request(String url, Map<String, String> headers, String body) {
        /** Os cabeçalhos levam a chave: ela não pode aparecer em registro nenhum. */
        @Override
        public String toString() { return "Request[" + url + "]"; }
    }

    public enum End { DONE, TOOLS, LENGTH, REFUSED, FAILED }

    /** O que deu errado, sem repetir o texto do serviço: ele pode trazer um pedaço da chave. */
    public enum Trouble {
        KEY("A chave não foi aceita.", "The key was not accepted."),
        DENIED("Esta chave não tem permissão para isso.", "This key is not allowed to do that."),
        MONEY("A conta do serviço está sem saldo.", "The service account has no credit left."),
        BUSY("O serviço está no limite ou cheio. Espere um pouco e tente de novo.", "The service is at its limit or busy. Wait a little and try again."),
        MODEL("Este modelo não existe ou não está disponível para esta conta.", "This model does not exist or is not available to this account."),
        BIG("A conversa ficou grande demais para este modelo. Comece uma nova.", "The conversation is too big for this model. Start a new one."),
        BAD("O serviço não aceitou o pedido. Este modelo talvez não aceite consultas.", "The service rejected the request. This model may not support tools."),
        SERVER("O serviço está com problemas.", "The service is having problems."),
        MOVED("O endereço manda para outro lugar, e a chave não segue junto. Confira o endereço.", "The address redirects elsewhere, and the key does not follow. Check the address."),
        TIME("O serviço demorou demais para responder.", "The service took too long to answer."),
        NET("Não deu para falar com o serviço. Confira a internet e o endereço.", "Could not reach the service. Check your internet and the address."),
        BROKEN("A resposta veio pela metade ou em um formato desconhecido.", "The answer was cut short or in an unknown format."),
        EMPTY("O modelo não escreveu nada.", "The model wrote nothing."),
        REFUSED("O modelo recusou esta pergunta.", "The model declined this question."),
        LOOP("O modelo pediu consultas demais e foi parado.", "The model asked for too many lookups and was stopped.");

        public final String pt, en;

        Trouble(String pt, String en) {
            this.pt = pt;
            this.en = en;
        }
    }

    private AiWire() { }

    // ---- endereço e chave

    /** O endereço limpo, ou nulo se não serve. Sem https só vale neste computador. */
    public static String address(String typed) {
        try {
            URI u = URI.create(typed.strip().replaceAll("/+$", ""));
            String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
            String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
            if (host.isEmpty() || u.getRawUserInfo() != null || u.getRawQuery() != null || u.getRawFragment() != null || u.getPort() > 65535) return null;
            if (!scheme.equals("https") && !(scheme.equals("http") && here(host))) return null;
            return scheme + "://" + host + (u.getPort() < 0 ? "" : ":" + u.getPort()) + (u.getRawPath() == null ? "" : u.getRawPath());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean here(String host) { return host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]"); }

    /** O servidor, sem o caminho: cada um tem a própria chave. */
    public static String origin(String address) {
        URI u = URI.create(address);
        int port = u.getPort() >= 0 ? u.getPort() : u.getScheme().equals("https") ? 443 : 80;
        return u.getScheme() + "://" + u.getHost() + ":" + port;
    }

    public static boolean key(String text) { return text.length() <= 512 && text.matches("[\\x21-\\x7e]+"); }

    public static boolean model(String text) { return text.length() <= 160 && text.matches("[A-Za-z0-9~][A-Za-z0-9._:/@+~-]*") && !text.contains(".."); }

    // ---- pedidos

    /** @param key vazia para um modelo local sem chave @param most o tamanho máximo da resposta, em tokens */
    public static Request chat(Site site, String base, String model, String key, String system, JsonArray history, List<Tool> tools, int most) {
        JsonObject body = new JsonObject();
        JsonArray offered = new JsonArray();
        String url;
        switch (site.kind) {
            case CLAUDE -> {
                url = base + "/messages";
                body.addProperty("model", model);
                body.addProperty("max_tokens", most);
                body.addProperty("stream", true);
                body.addProperty("system", system);
                body.add("cache_control", object("type", "ephemeral")); // a pergunta seguinte não paga de novo pelo começo da conversa
                for (Tool t : tools) {
                    JsonObject one = tool(t);
                    one.add("input_schema", t.schema);
                    offered.add(one);
                }
                body.add("tools", offered);
                body.add("messages", history.deepCopy());
            }
            case GEMINI -> {
                url = base + "/models/" + model + ":streamGenerateContent?alt=sse";
                body.add("systemInstruction", parts(null, object("text", system)));
                for (Tool t : tools) {
                    JsonObject one = tool(t);
                    one.add("parametersJsonSchema", t.schema);
                    offered.add(one);
                }
                JsonObject box = new JsonObject();
                box.add("functionDeclarations", offered);
                body.add("tools", list(box));
                body.add("contents", history.deepCopy());
                JsonObject limits = new JsonObject();
                limits.addProperty("maxOutputTokens", most);
                body.add("generationConfig", limits);
            }
            case RESPONSES -> {
                url = base + "/responses";
                body.addProperty("model", model);
                body.addProperty("stream", true);
                body.addProperty("store", false); // a conversa não fica guardada na conta
                body.addProperty("instructions", system);
                body.addProperty("max_output_tokens", most);
                for (Tool t : tools) {
                    JsonObject one = tool(t);
                    one.addProperty("type", "function");
                    one.add("parameters", t.schema);
                    one.addProperty("strict", false);
                    offered.add(one);
                }
                body.add("tools", offered);
                body.add("input", history.deepCopy());
            }
            default -> {
                url = base + "/chat/completions";
                body.addProperty("model", model);
                body.addProperty("stream", true);
                JsonObject usage = new JsonObject();
                usage.addProperty("include_usage", true);
                body.add("stream_options", usage);
                body.addProperty(site == Site.GROQ ? "max_completion_tokens" : "max_tokens", most);
                for (Tool t : tools) {
                    JsonObject one = tool(t);
                    one.add("parameters", t.schema);
                    JsonObject box = object("type", "function");
                    box.add("function", one);
                    offered.add(box);
                }
                body.add("tools", offered);
                JsonArray all = list(says("system", system));
                all.addAll(history.deepCopy());
                body.add("messages", all);
            }
        }
        return new Request(url, headers(site, key), body.toString());
    }

    /** A lista de modelos, que também prova que a chave vale. */
    public static Request models(Site site, String base, String key) {
        return new Request(base + "/models" + (site.kind == Kind.GEMINI ? "?pageSize=1000" : site.kind == Kind.CLAUDE ? "?limit=1000" : ""), headers(site, key), null);
    }

    /** O OpenRouter mostra os modelos a qualquer um: a chave é provada aqui. Nulo nos outros. */
    public static Request proof(Site site, String base, String key) { return site == Site.OPENROUTER ? new Request(base + "/key", headers(site, key), null) : null; }

    private static Map<String, String> headers(Site site, String key) {
        Map<String, String> all = new LinkedHashMap<>();
        all.put("Content-Type", "application/json");
        if (site.kind == Kind.CLAUDE) all.put("anthropic-version", "2026-10-21");
        if (!key.isEmpty()) switch (site.kind) {
            case CLAUDE -> all.put("x-api-key", key);
            case GEMINI -> all.put("x-goog-api-key", key); // nunca no endereço, que fica em registros
            default -> all.put("Authorization", "Bearer " + key);
        }
        return all;
    }

    /** Os modelos que servem para conversar, em ordem. */
    public static List<String> models(Site site, String json) {
        List<String> all = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray list = root.getAsJsonArray(site.kind == Kind.GEMINI ? "models" : "data");
            for (JsonElement e : list) {
                JsonObject one = e.getAsJsonObject();
                String name = text(one, site.kind == Kind.GEMINI ? "name" : "id").replaceFirst("^models/", "");
                if (site.kind == Kind.GEMINI && !(one.get("supportedGenerationMethods") instanceof JsonArray can && can.contains(new JsonPrimitive("generateContent")))) continue;
                if (site == Site.OPENAI && !name.matches("(gpt-|o\\d|chatgpt-).*")) continue;
                if (site == Site.OPENAI && name.matches(".*(audio|realtime|image|transcribe|tts|search|instruct).*")) continue;
                if (model(name) && all.size() < 2000) all.add(name);
            }
        } catch (RuntimeException e) {
            return null;
        }
        all.sort(String.CASE_INSENSITIVE_ORDER);
        return all;
    }

    // ---- a conversa

    public static void ask(Kind kind, JsonArray history, String text) { history.add(kind == Kind.GEMINI ? parts("user", object("text", text)) : says("user", text)); }

    /** Todas as respostas das consultas voltam juntas. */
    public static void results(Kind kind, JsonArray history, List<Answer> answers) {
        JsonArray together = new JsonArray();
        for (Answer a : answers) {
            switch (kind) {
                case CLAUDE -> {
                    JsonObject one = object("type", "tool_result");
                    one.addProperty("tool_use_id", a.call.id);
                    one.addProperty("content", a.result.toString());
                    if (a.failed) one.addProperty("is_error", true);
                    together.add(one);
                }
                case GEMINI -> {
                    JsonObject one = object("name", a.call.name);
                    if (!a.call.id.isEmpty()) one.addProperty("id", a.call.id);
                    one.add("response", a.result);
                    JsonObject part = new JsonObject();
                    part.add("functionResponse", one);
                    together.add(part);
                }
                case RESPONSES -> {
                    JsonObject one = object("type", "function_call_output");
                    one.addProperty("call_id", a.call.id);
                    one.addProperty("output", a.result.toString());
                    history.add(one);
                }
                default -> {
                    JsonObject one = says("tool", a.result.toString());
                    one.addProperty("tool_call_id", a.call.id);
                    history.add(one);
                }
            }
        }
        if (together.isEmpty()) return;
        JsonObject turn = object("role", "user");
        turn.add(kind == Kind.GEMINI ? "parts" : "content", together);
        history.add(turn);
    }

    /** Lê a resposta linha por linha, enquanto ela chega. */
    public static final class Reader {
        /** Uma parte da resposta do Claude ainda chegando. */
        private static final class Block {
            JsonObject json;
            final StringBuilder text = new StringBuilder();
            final StringBuilder sign = new StringBuilder();
            final StringBuilder input = new StringBuilder();
        }

        private static final class Asked {
            String id = "";
            final StringBuilder name = new StringBuilder();
            final StringBuilder input = new StringBuilder();
        }

        /** Muito acima de qualquer resposta de verdade. */
        private static final int MOST = 4_000_000;

        private final Kind kind;
        private final StringBuilder data = new StringBuilder();
        private final StringBuilder text = new StringBuilder();
        private final Map<Integer, Block> blocks = new TreeMap<>();
        private final Map<Integer, Asked> asked = new TreeMap<>();
        private final StringBuilder thought = new StringBuilder();
        private final JsonArray details = new JsonArray();
        private final JsonArray items = new JsonArray();
        private final List<Call> calls = new ArrayList<>();
        private End end;
        private String code = "";
        private int size;
        public long in;
        public long out;

        public Reader(Kind kind) { this.kind = kind; }

        public String said() { return text.toString(); }

        public List<Call> calls() { return calls; }

        /** Nulo se a resposta acabou antes da hora. */
        public End end() { return end == End.DONE && !calls.isEmpty() ? End.TOOLS : end; }

        public Trouble trouble() { return AiWire.trouble(0, code); }

        /** @return falso quando não adianta ler mais */
        public boolean line(String line) {
            size += line.length();
            if (size > MOST) {
                end = End.FAILED;
                return false;
            }
            if (line.startsWith("data:")) data.append(line, 5, line.length());
            else if (line.isEmpty() && !data.isEmpty()) {
                String event = data.toString().strip();
                data.setLength(0);
                if (!event.equals("[DONE]")) try {
                    read(JsonParser.parseString(event).getAsJsonObject());
                } catch (RuntimeException e) {
                    end = End.FAILED;
                }
            }
            return end != End.FAILED;
        }

        /** Acabou de chegar: junta o que falta. */
        public void close() {
            line("");
            if (kind != Kind.CHAT || end == null || end == End.FAILED) return;
            for (Asked a : asked.values()) calls.add(new Call(a.id, a.name.toString(), object(a.input.toString())));
        }

        private void read(JsonObject e) {
            if (e.get("error") instanceof JsonObject bad) {
                fail(bad);
                return;
            }
            switch (kind) {
                case CLAUDE -> claude(e);
                case GEMINI -> gemini(e);
                case RESPONSES -> responses(e);
                default -> chat(e);
            }
        }

        private void fail(JsonObject bad) {
            code = codes(bad);
            end = End.FAILED;
        }

        private void claude(JsonObject e) {
            int at = (int) number(e, "index");
            switch (text(e, "type")) {
                case "message_start" -> {
                    JsonObject u = inner(inner(e, "message"), "usage");
                    in = number(u, "input_tokens") + number(u, "cache_creation_input_tokens") + number(u, "cache_read_input_tokens");
                }
                case "content_block_start" -> {
                    Block b = new Block();
                    b.json = inner(e, "content_block").deepCopy();
                    b.text.append(text(b.json, text(b.json, "type").equals("thinking") ? "thinking" : "text"));
                    b.sign.append(text(b.json, "signature"));
                    blocks.put(at, b);
                }
                case "content_block_delta" -> {
                    Block b = blocks.get(at);
                    JsonObject d = inner(e, "delta");
                    switch (text(d, "type")) {
                        case "text_delta" -> {
                            b.text.append(text(d, "text"));
                            text.append(text(d, "text"));
                        }
                        case "thinking_delta" -> b.text.append(text(d, "thinking"));
                        case "signature_delta" -> b.sign.append(text(d, "signature"));
                        case "input_json_delta" -> b.input.append(text(d, "partial_json"));
                        default -> { }
                    }
                }
                case "content_block_stop" -> {
                    Block b = blocks.get(at);
                    switch (text(b.json, "type")) {
                        case "text" -> b.json.addProperty("text", b.text.toString());
                        case "thinking" -> {
                            b.json.addProperty("thinking", b.text.toString());
                            b.json.addProperty("signature", b.sign.toString());
                        }
                        case "tool_use" -> {
                            JsonObject input = b.input.isEmpty() ? inner(b.json, "input") : object(b.input.toString());
                            b.json.add("input", input == null ? new JsonObject() : input);
                            calls.add(new Call(text(b.json, "id"), text(b.json, "name"), input));
                        }
                        default -> { }
                    }
                }
                case "message_delta" -> {
                    out = Math.max(out, number(inner(e, "usage"), "output_tokens"));
                    end = switch (text(inner(e, "delta"), "stop_reason")) {
                        case "" -> end;
                        case "tool_use" -> End.TOOLS;
                        case "max_tokens", "model_context_window_exceeded" -> End.LENGTH;
                        case "refusal" -> End.REFUSED;
                        case "end_turn", "stop_sequence" -> End.DONE;
                        default -> End.FAILED;
                    };
                }
                default -> { }
            }
        }

        private void gemini(JsonObject e) {
            JsonObject u = inner(e, "usageMetadata");
            in = Math.max(in, number(u, "promptTokenCount") + number(u, "toolUsePromptTokenCount"));
            out = Math.max(out, number(u, "candidatesTokenCount") + number(u, "thoughtsTokenCount"));
            if (!text(inner(e, "promptFeedback"), "blockReason").isEmpty()) end = End.REFUSED;
            if (!(e.get("candidates") instanceof JsonArray all) || all.isEmpty()) return;
            JsonObject one = all.get(0).getAsJsonObject();
            if (inner(one, "content").get("parts") instanceof JsonArray parts) for (JsonElement p : parts) {
                JsonObject part = p.getAsJsonObject();
                items.add(part); // inteira: ela leva a assinatura do raciocínio
                boolean hidden = part.has("thought") && part.get("thought").getAsBoolean();
                if (!hidden) text.append(text(part, "text"));
                if (part.get("functionCall") instanceof JsonObject f) calls.add(new Call(text(f, "id"), text(f, "name"), inner(f, "args")));
            }
            String why = text(one, "finishReason");
            if (!why.isEmpty()) end = switch (why) {
                case "STOP" -> End.DONE;
                case "MAX_TOKENS" -> End.LENGTH;
                case "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII", "LANGUAGE" -> End.REFUSED;
                default -> End.FAILED;
            };
        }

        private void responses(JsonObject e) {
            JsonObject whole = inner(e, "response");
            JsonObject u = inner(whole, "usage");
            in = Math.max(in, number(u, "input_tokens"));
            out = Math.max(out, number(u, "output_tokens"));
            switch (text(e, "type")) {
                case "response.output_text.delta" -> text.append(text(e, "delta"));
                case "response.output_item.done" -> {
                    JsonObject item = inner(e, "item");
                    items.add(item);
                    if (text(item, "type").equals("function_call")) calls.add(new Call(text(item, "call_id"), text(item, "name"), object(text(item, "arguments"))));
                    if (item.get("content") instanceof JsonArray parts) for (JsonElement p : parts) if (text(p.getAsJsonObject(), "type").equals("refusal")) end = End.REFUSED;
                }
                case "response.completed" -> { if (end == null) end = End.DONE; }
                case "response.incomplete" -> end = text(inner(whole, "incomplete_details"), "reason").equals("content_filter") ? End.REFUSED : End.LENGTH;
                case "response.failed" -> fail(inner(whole, "error"));
                case "error" -> fail(e);
                default -> { }
            }
        }

        private void chat(JsonObject e) {
            JsonObject u = inner(e, "usage");
            in = Math.max(in, number(u, "prompt_tokens"));
            out = Math.max(out, number(u, "completion_tokens"));
            if (!(e.get("choices") instanceof JsonArray all) || all.isEmpty()) return;
            JsonObject one = all.get(0).getAsJsonObject();
            JsonObject d = inner(one, "delta");
            text.append(text(d, "content"));
            thought.append(text(d, "reasoning_content"));
            if (d.get("reasoning_details") instanceof JsonArray more) details.addAll(more);
            if (d.get("tool_calls") instanceof JsonArray more) for (JsonElement c : more) {
                JsonObject call = c.getAsJsonObject();
                Asked a = asked.computeIfAbsent(call.has("index") ? (int) number(call, "index") : asked.size(), k -> new Asked());
                if (!text(call, "id").isEmpty()) a.id = text(call, "id");
                a.name.append(text(inner(call, "function"), "name"));
                a.input.append(text(inner(call, "function"), "arguments"));
            }
            String why = text(one, "finish_reason");
            if (!why.isEmpty()) end = switch (why) {
                case "tool_calls", "function_call" -> End.TOOLS;
                case "length" -> End.LENGTH;
                case "content_filter" -> End.REFUSED;
                case "stop", "eos" -> End.DONE;
                default -> End.FAILED;
            };
        }

        /** Põe a resposta na conversa do jeito que veio. @return falso se não havia nada */
        public boolean keep(JsonArray history) {
            switch (kind) {
                case CLAUDE -> {
                    JsonArray all = new JsonArray();
                    blocks.values().forEach(b -> all.add(b.json));
                    if (all.isEmpty()) return false;
                    JsonObject turn = object("role", "assistant");
                    turn.add("content", all);
                    history.add(turn);
                }
                case GEMINI -> {
                    if (items.isEmpty()) return false;
                    JsonObject turn = object("role", "model");
                    turn.add("parts", items);
                    history.add(turn);
                }
                case RESPONSES -> {
                    if (items.isEmpty()) return false;
                    history.addAll(items);
                }
                default -> {
                    if (text.isEmpty() && calls.isEmpty()) return false;
                    JsonObject turn = says("assistant", text.toString());
                    if (!thought.isEmpty()) turn.addProperty("reasoning_content", thought.toString());
                    if (!details.isEmpty()) turn.add("reasoning_details", details);
                    if (!calls.isEmpty()) {
                        JsonArray all = new JsonArray();
                        for (Call c : calls) {
                            JsonObject f = object("name", c.name);
                            f.addProperty("arguments", c.input == null ? "{}" : c.input.toString());
                            JsonObject box = object("id", c.id);
                            box.addProperty("type", "function");
                            box.add("function", f);
                            all.add(box);
                        }
                        turn.add("tool_calls", all);
                    }
                    history.add(turn);
                }
            }
            return true;
        }
    }

    // ---- erros

    /** @param body o que o serviço escreveu; só os códigos são olhados */
    public static Trouble trouble(int status, String body) {
        String code = body == null ? "" : body;
        if (code.startsWith("{") || code.startsWith("[")) try {
            JsonElement root = JsonParser.parseString(code);
            JsonObject all = root.isJsonArray() ? root.getAsJsonArray().get(0).getAsJsonObject() : root.getAsJsonObject();
            code = all.get("error") instanceof JsonObject bad ? codes(bad) : "";
        } catch (RuntimeException e) {
            code = "";
        }
        if (code.contains("insufficient_quota") || code.contains("billing") || status == 402) return Trouble.MONEY;
        if (code.contains("API_KEY_INVALID") || code.contains("invalid_api_key") || code.contains("authentication_error") || status == 401) return Trouble.KEY;
        if (code.contains("context_length_exceeded") || code.contains("request_too_large") || status == 413) return Trouble.BIG;
        if (code.contains("model_not_found") || status == 404) return Trouble.MODEL;
        if (status == 403 || code.contains("permission")) return Trouble.DENIED;
        if (status == 429 || status == 503 || status == 529 || code.contains("rate_limit") || code.contains("overloaded") || code.contains("RESOURCE_EXHAUSTED")) return Trouble.BUSY;
        if (status >= 300 && status < 400) return Trouble.MOVED;
        if (status == 408 || status == 504) return Trouble.TIME;
        if (status >= 500 || code.contains("server_error") || code.contains("api_error")) return Trouble.SERVER;
        return status >= 400 ? Trouble.BAD : Trouble.BROKEN;
    }

    /** Só os códigos curtos, nunca a mensagem. */
    private static String codes(JsonObject bad) {
        StringBuilder all = new StringBuilder();
        for (String f : new String[] {"type", "code", "status"}) all.append(text(bad, f)).append(' ');
        if (bad.get("details") instanceof JsonArray more) for (JsonElement d : more) if (d instanceof JsonObject one) all.append(text(one, "reason")).append(' ');
        return all.toString().strip();
    }

    // ---- peças

    private static JsonObject tool(Tool t) {
        JsonObject one = object("name", t.name);
        one.addProperty("description", t.description);
        return one;
    }

    private static JsonObject says(String role, String text) {
        JsonObject one = object("role", role);
        one.addProperty("content", text);
        return one;
    }

    private static JsonObject parts(String role, JsonObject part) {
        JsonObject one = role == null ? new JsonObject() : object("role", role);
        one.add("parts", list(part));
        return one;
    }

    private static JsonObject object(String name, String value) {
        JsonObject one = new JsonObject();
        one.addProperty(name, value);
        return one;
    }

    private static JsonArray list(JsonObject one) {
        JsonArray all = new JsonArray();
        all.add(one);
        return all;
    }

    /** Nulo se não é um objeto. Sem argumentos vale como vazio. */
    private static JsonObject object(String json) {
        if (json.isBlank()) return new JsonObject();
        try {
            return JsonParser.parseString(json) instanceof JsonObject o ? o : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static JsonObject inner(JsonObject of, String name) { return of.get(name) instanceof JsonObject o ? o : new JsonObject(); }

    private static String text(JsonObject of, String name) { return of.get(name) instanceof JsonPrimitive p ? p.getAsString() : ""; }

    private static long number(JsonObject of, String name) { return of.get(name) instanceof JsonPrimitive p && p.isNumber() ? p.getAsLong() : 0; }
}
