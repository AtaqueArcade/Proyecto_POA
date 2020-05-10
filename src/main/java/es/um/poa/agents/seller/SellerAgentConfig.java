package es.um.poa.agents.seller;

import java.util.List;

public class SellerAgentConfig {
	List<Lot> lots;
	private boolean decision;
	private int controlReabastecer;
	private int contadorReabastecer;
	private int frecuenciaDeposito;
	private int frecuenciaReabastecer;

	@Override
	public String toString() {
		return "SellerAgentConfig [lots=" + lots + ", decision=" + decision + ", controlReabastecer="
				+ controlReabastecer + ", contadorReabastecer=" + contadorReabastecer + ", frecuenciaDeposito="
				+ frecuenciaDeposito + ", frecuenciaReabastecer=" + frecuenciaReabastecer + "]";
	}

	public List<Lot> getLots() {
		return lots;
	}

	public void setLots(List<Lot> lots) {
		this.lots = lots;
	}

	public boolean isDecision() {
		return decision;
	}

	public void setDecision(boolean decision) {
		this.decision = decision;
	}

	public int getControlReabastecer() {
		return controlReabastecer;
	}

	public void setControlReabastecer(int controlReabastecer) {
		this.controlReabastecer = controlReabastecer;
	}

	public int getContadorReabastecer() {
		return contadorReabastecer;
	}

	public void setContadorReabastecer(int contadorReabastecer) {
		this.contadorReabastecer = contadorReabastecer;
	}

	public int getFrecuenciaDeposito() {
		return frecuenciaDeposito;
	}

	public void setFrecuenciaDeposito(int frecuenciaDeposito) {
		this.frecuenciaDeposito = frecuenciaDeposito;
	}

	public int getFrecuenciaReabastecer() {
		return frecuenciaReabastecer;
	}

	public void setFrecuenciaReabastecer(int frecuenciaReabastecer) {
		this.frecuenciaReabastecer = frecuenciaReabastecer;
	}
	
}
