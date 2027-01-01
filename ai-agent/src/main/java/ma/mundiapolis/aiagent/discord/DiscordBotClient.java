package ma.mundiapolis.aiagent.discord;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.mundiapolis.aiagent.agent.EbankAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Client Discord du chatbot (actif seulement si DISCORD_BOT_TOKEN est defini).
 * Le bot repond aux messages prives et aux messages qui le mentionnent dans un salon.
 */
@Component
@ConditionalOnExpression("!'${discord.bot.token:}'.isBlank()")
public class DiscordBotClient extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordBotClient.class);
    private static final int DISCORD_MAX_LENGTH = 2000;

    private final EbankAgent agent;
    private final String token;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private JDA jda;

    public DiscordBotClient(EbankAgent agent, @Value("${discord.bot.token}") String token) {
        this.agent = agent;
        this.token = token;
    }

    @PostConstruct
    void start() {
        jda = JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.DIRECT_MESSAGES)
                .addEventListeners(this)
                .build();
        log.info("Bot Discord demarre");
    }

    @PreDestroy
    void stop() {
        if (jda != null) jda.shutdown();
        executor.shutdown();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        boolean isPrivate = !event.isFromGuild();
        boolean mentioned = event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser());
        if (!isPrivate && !mentioned) return;

        String question = event.getMessage().getContentDisplay()
                .replace("@" + event.getJDA().getSelfUser().getName(), "").trim();
        if (question.isEmpty()) return;

        event.getChannel().sendTyping().queue();
        // Appel du LLM hors du thread d'evenements JDA
        executor.submit(() -> {
            try {
                String answer = agent.askAsVisitor("discord-" + event.getChannel().getId(), question);
                for (int i = 0; i < answer.length(); i += DISCORD_MAX_LENGTH) {
                    event.getChannel().sendMessage(answer.substring(i, Math.min(answer.length(), i + DISCORD_MAX_LENGTH))).queue();
                }
            } catch (Exception e) {
                log.error("Erreur Discord", e);
                event.getChannel().sendMessage("Desole, une erreur est survenue.").queue();
            }
        });
    }
}
