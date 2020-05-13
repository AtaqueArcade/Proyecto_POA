package es.um.poa.messages;

import java.util.LinkedList;
import java.util.List;
import es.um.poa.agents.seller.Lot;

/**
 * Clase que representa los mensajes que se involucran al depositar lotes en la
 * lonja
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajeLotes implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * Lista de lotes que contiene el mensaje
	 */
	private List<Lot> lotes = new LinkedList<Lot>();

	/**
	 * @return La lista de lotes que contiene el mensaje
	 */
	public List<Lot> getLotes() {
		return lotes;
	}

	/**
	 * @param lotes Lista de lotes que queremos establecer como contenido del mensaje
	 */
	public void setLotes(List<Lot> lotes) {
		this.lotes = lotes;
	}

}
