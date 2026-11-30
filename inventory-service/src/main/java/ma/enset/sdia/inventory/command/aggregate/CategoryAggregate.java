package ma.enset.sdia.inventory.command.aggregate;

import lombok.NoArgsConstructor;
import ma.enset.sdia.common.inventory.InventoryCommands.CreateCategoryCommand;
import ma.enset.sdia.common.inventory.InventoryEvents.CategoryCreatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@NoArgsConstructor
public class CategoryAggregate {

    @AggregateIdentifier
    private String id;
    private String name;

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand cmd) {
        if (cmd.name() == null || cmd.name().isBlank())
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        apply(new CategoryCreatedEvent(cmd.id(), cmd.name().trim(), cmd.description()));
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent e) {
        this.id = e.id();
        this.name = e.name();
    }
}
