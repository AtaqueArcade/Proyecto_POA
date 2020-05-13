package es.um.poa.messages;

import es.um.poa.agents.seller.Lot;

/**
 * Clase que representa los mensajes que se involucran al subastar un lote en la lonja
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajeSubasta implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * Lote que se subasta
	 */
	private Lot lote;
	
	/**
	 * Precio que tiene el lote que se subasta
	 */
	private double precio;

	/**
	 * @return Lote que contiene el mensaje
	 */
	public Lot getLote() {
		return lote;
	}

	/**
	 * @param lote Lote que queremos fijar como contenido del mensaje
	 */
	public void setLote(Lot lote) {
		this.lote = lote;
	}

	/**
	 * @return Precio del lote que se subasta
	 */
	public double getPrecio() {
		return precio;
	}

	/**
	 * @param precio Precio que queremos fijar como contenido del mensaje
	 */
	public void setPrecio(double precio) {
		this.precio = precio;
	}
}
