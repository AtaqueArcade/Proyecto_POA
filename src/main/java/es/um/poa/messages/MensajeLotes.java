package es.um.poa.messages;
import java.util.LinkedList;
import java.util.List;
import es.um.poa.agents.seller.Lot;

public class MensajeLotes implements java.io.Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private List<Lot> lotes = new LinkedList<Lot>();;

	public List<Lot> getLotes() {
		return lotes;
	}

	public void setLotes(List<Lot> lotes) {
		this.lotes = lotes;
	}

}
