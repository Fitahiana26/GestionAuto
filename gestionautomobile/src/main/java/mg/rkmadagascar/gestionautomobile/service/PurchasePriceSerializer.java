package mg.rkmadagascar.gestionautomobile.service;

import java.math.BigDecimal;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/**
 * Le prix d'achat n'est envoyé qu'au Super Administrateur. Placé sur le champ lui-même, le contrôle
 * vaut pour toutes les réponses qui contiennent une voiture (ventes, stock, dépenses, paiements...).
 */
public class PurchasePriceSerializer extends ValueSerializer<BigDecimal> {

    @Override
    public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) {
        if (SecurityUtils.isSuperAdmin()) {
            generator.writeNumber(value);
        } else {
            generator.writeNull();
        }
    }
}
