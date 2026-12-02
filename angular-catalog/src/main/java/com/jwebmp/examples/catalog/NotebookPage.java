package com.jwebmp.examples.catalog;

import com.jwebmp.angular.forms.AngularFormMessages;
import com.jwebmp.angular.forms.enumerations.InputErrorValidations;
import com.jwebmp.core.base.angular.client.annotations.angular.NgComponent;
import com.jwebmp.core.base.angular.client.annotations.references.NgImportModule;
import com.jwebmp.core.base.angular.client.annotations.references.NgImportReference;
import com.jwebmp.core.base.angular.client.annotations.routing.NgRoutable;
import com.jwebmp.core.base.angular.client.services.interfaces.INgComponent;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.core.base.html.Button;
import com.jwebmp.core.base.angular.client.annotations.references.NgComponentReference;
import com.jwebmp.core.base.angular.client.annotations.structures.NgField;
import com.jwebmp.core.base.angular.client.annotations.structures.NgSignal;
import com.jwebmp.core.base.html.inputs.InputEmailType;
import com.jwebmp.plugins.angular.material.accordion.*;

@NgComponentReference(StockQuery.class)
@NgImportReference(value = "inject", reference = "@angular/core")
@NgSignal(referenceName = "quantity", type = "number", value = "1")
@NgField("readonly stock = inject(StockQuery);")
@NgComponent("catalog-notebook")
@NgRoutable(path = "products/notebook")
@NgImportReference(value = "FormsModule", reference = "@angular/forms")
@NgImportModule("FormsModule")
@NgImportReference(value = "CommonModule", reference = "@angular/common")
@NgImportModule("CommonModule")
public class NotebookPage extends DivSimple<NotebookPage> implements INgComponent<NotebookPage> {
    public NotebookPage() {
        var panel = new MatAccordionPanel();
        panel.add(new MatAccordionHeader().add(new MatAccordionHeaderTitle().setText("Notebook specifications")));
        panel.add(new MatAccordionContent().setText("48 numbered pages"));
        add(new MatAccordion().add(panel));

        add(new Button<>().setText("Add another notebook").addAttribute("(click)", "quantity.set(quantity() + 1)"));
        add(new DivSimple<>().setID("quantity").setText("{{ quantity() }}"));
        var email = new InputEmailType<>();
        email.setID("catalog-email");
        email.setName("email");
        email.addAttribute("aria-label", "Email address");
        email.addAttribute("#email", "ngModel");
        email.addAttribute("ngModel", "");
        email.addAttribute("email", "");
        email.addAttribute("required", "");
        add(email);
        add(new Button<>().setText("Check stock").addAttribute("(click)", "stock.execute({id: 'notebook'})"));
        add(new Button<>().setText("Check unavailable stock").addAttribute("(click)", "stock.execute({id: 'missing'})"));
        add(new DivSimple<>().setID("stock-result").setText("{{ stock.error() ? 'Stock unavailable' : stock.data()?.availability }}"));
        add(new AngularFormMessages<>(email).addMessage(InputErrorValidations.email, "Enter a valid email address"));
    }
}
