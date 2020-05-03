package es.um.poa.messages;

public class MensajeCredito implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private double credito;

	public double getCredito() {
		return credito;
	}

	public void setCredito(double credito) {
		this.credito = credito;
	}

}
