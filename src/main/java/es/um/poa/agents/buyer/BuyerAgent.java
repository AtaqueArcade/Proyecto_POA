package es.um.poa.agents.buyer;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import org.yaml.snakeyaml.Yaml;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeCredito;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;

public class BuyerAgent extends POAAgent {

	private AID lonjaAgent = new AID("Lonja", AID.ISLOCALNAME);
	private static final long serialVersionUID = 1L;
	private float saldo; // Lo usare despues

	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			BuyerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {
				saldo = config.getBudget();

				// Registrar en la lonja
				ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
				request.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.REGISTRO);
				MensajeRegistro mr = new MensajeRegistro();
				mr.setRol("buyer");
				try {
					request.setContentObject(mr);
				} catch (IOException e) {
					e.printStackTrace();
				}
				addBehaviour(new Protocolo_registro_comprador(this, request));

				// Añadir crédito a la cuenta del comprador
				request = new ACLMessage(ACLMessage.REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.CREDITO);
				MensajeCredito mc = new MensajeCredito();
				mc.setCredito(saldo);
				try {
					request.setContentObject(mc);
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				addBehaviour(new Protocolo_apertura_credito(this, 12000, request));
			} else {
				doDelete();
			}
		} else {
			getLogger().info("ERROR", "Requiere fichero de cofiguracion.");
			doDelete();
		}
	}

	private BuyerAgentConfig initAgentFromConfigFile(String fileName) {
		BuyerAgentConfig config = null;
		try {
			Yaml yaml = new Yaml();
			InputStream inputStream;
			inputStream = new FileInputStream(fileName);
			config = yaml.load(inputStream);
			getLogger().info("initAgentFromConfigFile", config.toString());
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
		return config;
	}

	private class Protocolo_registro_comprador extends AchieveREInitiator {
		private static final long serialVersionUID = 1L;

		public Protocolo_registro_comprador(Agent a, ACLMessage msg) {
			super(a, msg);
		}

		@Override
		protected void handleAgree(ACLMessage agree) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente comprador " + getAgent().getName() + " registrado");

		}

		@Override
		protected void handleRefuse(ACLMessage refuse) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente comprador " + getAgent().getName() + " no registrado");
		}
	}

	private class Protocolo_apertura_credito extends TickerBehaviour {

		private static final long serialVersionUID = 1L;
		ACLMessage request;

		public Protocolo_apertura_credito(Agent a, long period, ACLMessage request) {
			super(a, period);
			this.request = request;
		}

		@Override
		protected void onTick() {
			if (saldo > 0) {
				myAgent.send(request);
				saldo = 0;
			}
			ACLMessage response = myAgent.receive(mt);

		}
	}
}
