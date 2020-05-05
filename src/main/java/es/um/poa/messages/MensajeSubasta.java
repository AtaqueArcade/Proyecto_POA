package es.um.poa.messages;

import es.um.poa.agents.seller.Lot;

public class MensajeSubasta implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private Lot lote;
	private double precio;

	public Lot getLote() {
		return lote;
	}

	public void setLote(Lot lote) {
		this.lote = lote;
	}

	public double getPrecio() {
		return precio;
	}

	public void setPrecio(double precio) {
		this.precio = precio;
	}
}
