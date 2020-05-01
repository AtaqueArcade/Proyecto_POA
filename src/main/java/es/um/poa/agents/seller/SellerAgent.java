package es.um.poa.agents.seller;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import org.yaml.snakeyaml.Yaml;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeLotes;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.tokens.Tokens;

public class SellerAgent extends POAAgent {
	private AID lonjaAgent = new AID("Lonja", AID.ISLOCALNAME);
	private static final long serialVersionUID = 1L;
	private List<Lot> lotes;

	public void setup() {
		super.setup();

		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			SellerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {
				this.lotes = config.getLots();

				// Registro en la lonja
				ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
				request.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.REGISTRO);
				MensajeRegistro mr = new MensajeRegistro();
				mr.setRol("seller");
				try {
					request.setContentObject(mr);
				} catch (IOException e) {
					e.printStackTrace();
				}
				addBehaviour(new Protocolo_registro_vendedor(this, request));

				// Añade mercancía periodicamente
				addBehaviour(new Protocolo_deposito(this, 6000));

			} else {
				doDelete();
			}
		} else {
			getLogger().info("ERROR", "Requiere fichero de cofiguraciÃ³n.");
			doDelete();
		}
	}

	private SellerAgentConfig initAgentFromConfigFile(String fileName) {
		SellerAgentConfig config = null;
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

	private class Protocolo_registro_vendedor extends AchieveREInitiator {
		private static final long serialVersionUID = 1L;

		public Protocolo_registro_vendedor(Agent a, ACLMessage msg) {
			super(a, msg);
		}

		@Override
		protected void handleAgree(ACLMessage agree) {
			getLogger().info("Protocolo_registro_vendedor", "Agente vendedor" + getAgent().getName() + " registrado");

		}

		@Override
		protected void handleRefuse(ACLMessage refuse) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente vendedor " + getAgent().getName() + " no registrado");
		}
	}

	private class Protocolo_deposito extends TickerBehaviour {

		public Protocolo_deposito(Agent a, long period) {
			super(a, period);
		}

		private static final long serialVersionUID = 1L;

		public void onTick() {
			ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
			request.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
			request.setPerformative(ACLMessage.REQUEST);
			request.addReceiver(lonjaAgent);
			request.setConversationId(Tokens.LOTES);
			MensajeLotes ml = new MensajeLotes();
			ml.setLotes(lotes);
			try {
				request.setContentObject(ml);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			myAgent.send(request);
			getLogger().info("Protocolo_deposito", "Lotes enviados");
			// Analizar respuesta, eliminar lotes locales
			// Recargar lotes?
		}
	}
}
