package es.um.poa.messages;

/**
 * Clase que representa los mensajes que se involucran al registrar en la lonja
 * los distintos agentes
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class MensajeRegistro implements java.io.Serializable {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * Rol que ejerce el agente que se registra, en nuestro caso o bien comprador o bien vendedor
	 */
	private String rol;

	/**
	 * @param rol Rol que queremos establecer como contenido del mensaje
	 */
	public void setRol(String rol) {
		this.rol = rol;
	}

	/**
	 * @return Rol que contiene el mensaje
	 */
	public String getRol() {
		return rol;
	}
}
