package es.um.poa.messages;

import java.util.List;
import es.um.poa.agents.seller.Lot;

public class MensajeCompra implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private List<Lot> lotes;
	private double creditoRestante;

	public List<Lot> getLotes() {
		return lotes;
	}

	public void setLotes(List<Lot> lotes) {
		this.lotes = lotes;
	}

	public double getCteditoRestante() {
		return creditoRestante;
	}

	public void setCreditoRestante(double creditoRestante) {
		this.creditoRestante = creditoRestante;
	}
}
