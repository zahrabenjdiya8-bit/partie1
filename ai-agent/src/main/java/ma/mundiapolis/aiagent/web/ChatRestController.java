package ma.mundiapolis.aiagent.web;

import ma.mundiapolis.aiagent.agent.EbankAgent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

/** Client REST du chatbot, réservé aux conseillers. */
@RestController
@RequestMapping("/chat")
@PreAuthorize("hasRole('CONSEILLER')")
public class ChatRestController {

    private final EbankAgent agent;

    public ChatRestController(EbankAgent agent) {
        this.agent = agent;
    }

    /** Exemple : GET /chat?query=Donne moi la liste des clients */
    @GetMapping(produces = "text/plain;charset=UTF-8")
    public String chat(@RequestParam String query,
                       @RequestParam(defaultValue = "rest-default") String conversationId,
                       Principal user) {
        return agent.askAsAdviser(user.getName() + "-" + conversationId, query);
    }

    /** Exemple : POST /chat {"conversationId":"u1","query":"Cree le client ali, ali@gmail.com"} */
    @PostMapping
    public Map<String, String> chat(@RequestBody ChatRequest request, Principal user) {
        String id = request.conversationId() == null ? "rest-default" : request.conversationId();
        return Map.of("conversationId", id, "answer", agent.askAsAdviser(user.getName() + "-" + id, request.query()));
    }

    public record ChatRequest(String conversationId, String query) {}
}
