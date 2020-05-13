package es.um.poa.messages;

import java.util.List;
import es.um.poa.agents.seller.Lot;

/**
 * Clase que representa los mensajes que se involucran al compra de lotes
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajeCompra implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Lista de lotes comprados por un agente comprador
	 */
	private List<Lot> lotes;

	/**
	 * Cantidad de dinero que tiene el comprador una vez puja y gana un lote
	 */
	private double creditoRestante;

	/**
	 * @return Lista de lotes comprados
	 */
	public List<Lot> getLotes() {
		return lotes;
	}

	/**
	 * @param lotes Lotes que queremos fijar como comprados
	 */
	public void setLotes(List<Lot> lotes) {
		this.lotes = lotes;
	}

	/**
	 * @return Credito restante tras una puja por parte de un agente comprador
	 */
	public double getCreditoRestante() {
		return creditoRestante;
	}

	/**
	 * @param creditoRestante Credito que queremos fijar como restante tras una puja
	 */
	public void setCreditoRestante(double creditoRestante) {
		this.creditoRestante = creditoRestante;
	}
}
