package es.um.poa.messages;

public class MensajePago implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private double cantidad;

	public double getCantidad() {
		return cantidad;
	}

	public void setCantidad(double cantidad) {
		this.cantidad = cantidad;
	}

}
