package ma.mundiapolis.customerservice.mcp;

import ma.mundiapolis.customerservice.domain.Customer;
import ma.mundiapolis.customerservice.service.CustomerService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Outils MCP de gestion des clients. L'agent ne les propose qu'aux conseillers. */
@Component
public class CustomerMcpTools {

    private final CustomerService customerService;

    public CustomerMcpTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Tool(name = "getAllCustomers", description = "Retourne la liste de tous les clients de la banque (id, nom, email)")
    public List<Customer> getAllCustomers() {
        return customerService.findAll();
    }

    @Tool(name = "getCustomerById", description = "Retourne un client de la banque à partir de son identifiant")
    public Customer getCustomerById(@ToolParam(description = "Identifiant du client") Long id) {
        return customerService.findById(id);
    }

    @Tool(name = "createCustomer", description = "Crée un nouveau client dans la banque à partir de son nom et de son email")
    public Customer createCustomer(@ToolParam(description = "Nom du client") String name,
                                   @ToolParam(description = "Adresse email du client") String email) {
        return customerService.create(new Customer(name, email));
    }
}
