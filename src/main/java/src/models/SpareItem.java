package src.models;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Data
@Entity
public class SpareItem {
    @Id
    private String spareCode;
    private String spareName;
    private String spareDescription;
    private String spareType;
    private String spareStatus;
    private String price;
    private String quantity;
    private String updatedAt;

    @Override
    public String toString() {
        return "spareCode=" + this.getSpareCode() + ";spareName=" + this.getSpareName() + ";spareDescription=" + this.getSpareDescription() + ";spareType=" + this.getSpareType() + ";spareStatus=" + this.getSpareStatus() + ";price=" + this.getPrice() + ";quantity=" + this.getQuantity() + ";updatedAt=" + this.getUpdatedAt() + "\n";
    }
}
