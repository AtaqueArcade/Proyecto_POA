package es.um.poa.messages;

public class MensajeSubscripcion implements java.io.Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private String rol;

	public void setRol(String rol) {
		this.rol = rol;
	}

	public String getRol() {
		return rol;
	}
}
