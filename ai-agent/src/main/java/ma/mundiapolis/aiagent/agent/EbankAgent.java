package ma.mundiapolis.aiagent.agent;

import ma.mundiapolis.aiagent.credit.ClientTools;
import ma.mundiapolis.aiagent.mcp.McpToolGateway;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.stereotype.Service;

/**
 * Agent IA de la banque (LLM Groq via Spring AI). Les outils dépendent du profil : un conseiller gère les clients
 * via MCP, un client Telegram n'accède qu'à ses propres données, un visiteur n'a aucun outil.
 */
@Service
public class EbankAgent {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel de la banque E-Bank.
            Utilise les outils mis à ta disposition pour obtenir des données réelles :
            n'invente jamais un client, un montant, une référence ou un statut.
            Ne promets jamais qu'un crédit sera accepté et n'affirme jamais avoir enregistré une demande.
            Si une information est introuvable, dis-le clairement.
            Réponds dans la langue de l'utilisateur, de façon concise et sans mise en forme Markdown.
            """;

    private final ChatClient chatClient;
    private final McpToolGateway mcp;

    public EbankAgent(ChatClient.Builder builder, ChatMemory memory, McpToolGateway mcp) {
        this.mcp = mcp;
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build()).build();
    }

    public String askAsAdviser(String conversationId, String question) {
        return prompt(conversationId, question)
                .toolCallbacks(new SyncMcpToolCallbackProvider(mcp.client("customer")).getToolCallbacks())
                .call().content();
    }

    public String askAsClient(String conversationId, String question, ClientTools tools) {
        return prompt(conversationId, question).tools(tools).call().content();
    }

    public String askAsVisitor(String conversationId, String question) {
        return prompt(conversationId, question).call().content();
    }

    private ChatClient.ChatClientRequestSpec prompt(String conversationId, String question) {
        return chatClient.prompt().user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));
    }
}
