package es.um.poa.agents.seller;

import java.util.List;

/**
 * Clase que representa las distintas configuraciones que tiene el agente
 * vendedor
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class SellerAgentConfig {

	// -------------
	// Atributos
	// -------------

	/**
	 * Lotes que ofrece el vendedor a la lonja
	 */
	private List<Lot> lots;

	/**
	 * Lotes que repondrá el vendedor
	 */
	private List<Lot> capturas;

	/**
	 * Variable que servira para saber si el vendedor cobra cuando la lonja se lo
	 * indica o si intenta cobrar cuando el quiere
	 */
	private boolean decision;

	/**
	 * Variable que indica el numero de veces que el vendedor reabastece su
	 * mercancia
	 */
	private int controlReabastecer;

	/**
	 * Variable de control que usaremos para saber si hemos llegado al limite de
	 * veces que el vendedor deberia reabastecer su mercancia
	 */
	private int contadorReabastecer;

	/**
	 * Frecuencia con la que se depositan los lotes en la lonja
	 */
	private int frecuenciaDeposito;

	/**
	 * Frecuencia con la que el vendedor reabastece su mercancia
	 */
	private int frecuenciaReabastecer;

	@Override
	public String toString() {
		return "SellerAgentConfig [lots=" + lots + ", decision=" + decision + ", controlReabastecer="
				+ controlReabastecer + ", contadorReabastecer=" + contadorReabastecer + ", frecuenciaDeposito="
				+ frecuenciaDeposito + ", frecuenciaReabastecer=" + frecuenciaReabastecer + "]";
	}

	/**
	 * @return Lista de lotes que posee el agente vendedor
	 */
	public List<Lot> getLots() {
		return lots;
	}

	/**
	 * @param lots Lista de lotes que queremos fijar como mercancia del vendedor
	 */
	public void setLots(List<Lot> lots) {
		this.lots = lots;
	}

	/**
	 * @return Variable que indica el tipo de decision que tomara el agente vendedor
	 *         a la hora de recibir los pagos por sus lotes ya vendidos
	 */
	public boolean isDecision() {
		return decision;
	}

	/**
	 * @param decision Variable que queremos fijar para decidir el comportamiento
	 *                 del agente vendedor de cara a recibir los pagos de sus lotes
	 *                 ya vendidos
	 */
	public void setDecision(boolean decision) {
		this.decision = decision;
	}

	/**
	 * @return Variable que indica el numero de veces que el agente vendedor
	 *         reabastece su mercancia
	 */
	public int getControlReabastecer() {
		return controlReabastecer;
	}

	/**
	 * @param controlReabastecer Variable que queremos fijar como numero de veces
	 *                           que el agente vendedor reabastecera su mercancia
	 */
	public void setControlReabastecer(int controlReabastecer) {
		this.controlReabastecer = controlReabastecer;
	}

	/**
	 * @return Numero de veces que el vendedor ha reabastecido su mercancia
	 */
	public int getContadorReabastecer() {
		return contadorReabastecer;
	}

	/**
	 * @param contadorReabastecer Variable que queremos fijar como numero de veces
	 *                            que el vendedor ha reabastecido ya su mercancia
	 */
	public void setContadorReabastecer(int contadorReabastecer) {
		this.contadorReabastecer = contadorReabastecer;
	}

	/**
	 * @return Frecuencia con la que la mercancia del agente vendedor es depositada
	 *         en la lonja
	 */
	public int getFrecuenciaDeposito() {
		return frecuenciaDeposito;
	}

	/**
	 * @param frecuenciaDeposito Frecuencia que queremos fijar para que el agente
	 *                           vendedor deposite su mercancia en la lonja
	 */
	public void setFrecuenciaDeposito(int frecuenciaDeposito) {
		this.frecuenciaDeposito = frecuenciaDeposito;
	}

	/**
	 * @return Frecuencia con la que la mercancia del agente vendedor es
	 *         reabastecida
	 */
	public int getFrecuenciaReabastecer() {
		return frecuenciaReabastecer;
	}

	/**
	 * @param frecuenciaReabastecer Frecuencia que queremos fijar para que el agente
	 *                              vendedor reabastezca su mercancia
	 */
	public void setFrecuenciaReabastecer(int frecuenciaReabastecer) {
		this.frecuenciaReabastecer = frecuenciaReabastecer;
	}

	/**
	 * @return Los lotes que se reabastecen
	 */
	public List<Lot> getCapturas() {
		return capturas;
	}

	/**
	 * @param capturas Los lotes que fijamos para reabastecer al vendedor
	 */
	public void setCapturas(List<Lot> capturas) {
		this.capturas = capturas;
	}
}
