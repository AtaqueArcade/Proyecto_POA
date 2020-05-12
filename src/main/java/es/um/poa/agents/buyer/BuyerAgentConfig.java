package es.um.poa.agents.buyer;

import java.util.List;

public class BuyerAgentConfig {
	private float budget;
	private List<Target> objetivos;

	@Override
	public String toString() {
		return "BuyerAgentConfig [budget=" + budget + ", objetivos=" + objetivos + "]";
	}

	public float getBudget() {
		return budget;
	}

	public void setBudget(float budget) {
		this.budget = budget;
	}

	public List<Target> getObjetivos() {
		return objetivos;
	}

	public void setObjetivos(List<Target> objetivos) {
		this.objetivos = objetivos;
	}
}
