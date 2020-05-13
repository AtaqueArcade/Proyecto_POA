package es.um.poa.messages;

/**
 * Clase que representa los mensajes que se involucran al dar de alta una linea
 * de credito
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajeCredito implements java.io.Serializable {
	
	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Cantidad de dinero
	 */
	private double credito;

	/**
	 * @return Cantida de dinero que se envia en el mensaje
	 */
	public double getCredito() {
		return credito;
	}

	/**
	 * @param credito Dinero que queremos fijar en el mensaje
	 */
	public void setCredito(double credito) {
		this.credito = credito;
	}

}
