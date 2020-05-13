package es.um.poa.messages;

/**
 * Clase que representa los mensajes que se involucran al hacer los pagos de los
 * distintos lotes vendidos en la lonja
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajePago implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * Cantidad de dinero que se va a pagar
	 */
	private double cantidad;

	/**
	 * @return Cantidad de dinero que contiene el mensaje
	 */
	public double getCantidad() {
		return cantidad;
	}

	/**
	 * @param cantidad Cantidad de dinero que se establece como contenido del mensaje
	 */
	public void setCantidad(double cantidad) {
		this.cantidad = cantidad;
	}

}
