package es.um.poa.agents.buyer;

import java.util.List;

/**
 * Clase que representa las distintas configuraciones que tiene el agente
 * comprador
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class BuyerAgentConfig {

	// -------------
	// Atributos
	// -------------

	/**
	 * Numero que representa la cantidad de dinero que tiene el agente comprador
	 */
	private float budget;

	/**
	 * Lista que contiene los Targets de cada agente comprador a la hora de pujar en
	 * una subasta
	 */
	private List<Target> objetivos;

	@Override
	public String toString() {
		return "BuyerAgentConfig [budget=" + budget + ", objetivos=" + objetivos + "]";
	}

	/**
	 * @return La cantidad de dinero que tiene el agente comprador en su cartera
	 */
	public float getBudget() {
		return budget;
	}

	/**
	 * @param budget Cantidad de dinero que queremos fijar como cartera del agente
	 */
	public void setBudget(float budget) {
		this.budget = budget;
	}

	/**
	 * @return La lista de Targets de cada agente comprador
	 */
	public List<Target> getObjetivos() {
		return objetivos;
	}

	/**
	 * @param objetivos Lista de Targets que queremos fijar para el agente comprador
	 */
	public void setObjetivos(List<Target> objetivos) {
		this.objetivos = objetivos;
	}
}
