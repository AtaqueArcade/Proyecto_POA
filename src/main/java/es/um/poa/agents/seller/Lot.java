package es.um.poa.agents.seller;

/**
 * Clase que representa los Lotes que tiene un vendedor
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class Lot implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------
	
	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * Numero de kilos que pesa el lote
	 */
	private float kg;
	
	/**
	 * Tipo de pescado que contiene el lote
	 */
	private String type;

	@Override
	public String toString() {
		return "Lot [kg=" + kg + ", type=" + type + "]";
	}

	/**
	 * @return Numero de kilos que pesa el lote
	 */
	public float getKg() {
		return kg;
	}

	/**
	 * @param kg Numero de kilos que queremos establecer como peso del lote
	 */
	public void setKg(float kg) {
		this.kg = kg;
	}

	/**
	 * @return Tipo de pez que contiene el lote
	 */
	public String getType() {
		return type;
	}

	/**
	 * @param type Tipo de pez que queremos establecer en el lote
	 */
	public void setType(String type) {
		this.type = type;
	}
}
