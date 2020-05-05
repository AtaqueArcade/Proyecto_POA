package es.um.poa.agents.seller;

import java.util.List;

public class SellerAgentConfig {
	List<Lot> lots;
	private boolean decision;

	@Override
	public String toString() {
		return "SellerAgentConfig [lots=" + lots + ", decision=" + decision + "]";
	}

	public List<Lot> getLots() {
		return lots;
	}

	public void setLots(List<Lot> lots) {
		this.lots = lots;
	}

	public boolean getDecision() {
		return decision;
	}

	public void setDecision(boolean decision) {
		this.decision = decision;
	}
	
}
