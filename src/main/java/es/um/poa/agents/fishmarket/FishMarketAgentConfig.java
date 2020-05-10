package es.um.poa.agents.fishmarket;

public class FishMarketAgentConfig {
	private int numberOfLanes;
	private double precioInicial;
	private double precioMinimo;
	private double decaidaDePrecio;
	private int ratioDecaida;
	private double comisionLonja;
	
	@Override
	public String toString() {
		return "FishMarketAgentConfig [numberOfLanes=" + numberOfLanes + ", precioInicial=" + precioInicial
				+ ", precioMinimo=" + precioMinimo + ", decaidaDePrecio=" + decaidaDePrecio + ", ratioDecaida="
				+ ratioDecaida + ", comisionLonja=" + comisionLonja + "]";
	}
	
	public int getNumberOfLanes() {
		return numberOfLanes;
	}
	public void setNumberOfLanes(int numberOfLanes) {
		this.numberOfLanes = numberOfLanes;
	}

	public double getPrecioInicial() {
		return precioInicial;
	}

	public void setPrecioInicial(double precioInicial) {
		this.precioInicial = precioInicial;
	}

	public double getPrecioMinimo() {
		return precioMinimo;
	}

	public void setPrecioMinimo(double precioMinimo) {
		this.precioMinimo = precioMinimo;
	}

	public double getDecaidaDePrecio() {
		return decaidaDePrecio;
	}

	public void setDecaidaDePrecio(double decaidaDePrecio) {
		this.decaidaDePrecio = decaidaDePrecio;
	}

	public int getRatioDecaida() {
		return ratioDecaida;
	}

	public void setRatioDecaida(int ratioDecaida) {
		this.ratioDecaida = ratioDecaida;
	}

	public double getComisionLonja() {
		return comisionLonja;
	}

	public void setComisionLonja(double comisionLonja) {
		this.comisionLonja = comisionLonja;
	}
}


