package es.um.poa.agents.fishmarket;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import org.yaml.snakeyaml.Yaml;
import jade.domain.FIPAException;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.domain.FIPAAgentManagement.RefuseException;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREResponder;

public class FishMarketAgent extends POAAgent {

	private static final long serialVersionUID = 1L;
	private Set<AID> sellers;
	private Set<AID> buyers;

	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			FishMarketAgentConfig config = initAgentFromConfigFile(configFile);

			if (config != null) {
				this.sellers = new HashSet<AID>();
				this.buyers = new HashSet<AID>();
				DFAgentDescription dfd = new DFAgentDescription();
				dfd.setName(getAID());
				ServiceDescription sd = new ServiceDescription();
				sd.setName("Lonja");
				sd.setType("Lonja");
				dfd.addServices(sd);
				try {
					DFService.register(this, dfd);
				} catch (FIPAException fe) {
					fe.printStackTrace();
				}

				// Registrar agentes en la lonja
				MessageTemplate template = MessageTemplate.MatchConversationId(Tokens.REGISTRO);
				addBehaviour(new Protocolo_registro_respuesta(this, template));

				// Admitir lotes de los vendedores
				template = MessageTemplate.MatchConversationId(Tokens.LOTES);
				addBehaviour(new Protocolo_deposito_respuesta(this, template));

			}
		} else {
			this.getLogger().info("ERROR", "Requiere fichero de cofiguraci√≥n.");
			doDelete();
		}
	}

	private FishMarketAgentConfig initAgentFromConfigFile(String fileName) {
		FishMarketAgentConfig config = null;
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

	private class Protocolo_registro_respuesta extends AchieveREResponder {
		private static final long serialVersionUID = 1L;
		MensajeRegistro mr;

		public Protocolo_registro_respuesta(Agent a, MessageTemplate mt) {
			super(a, mt);
		}

		@Override
		protected ACLMessage handleRequest(ACLMessage request) throws NotUnderstoodException, RefuseException {
			try {
				mr = (MensajeRegistro) request.getContentObject();
			} catch (UnreadableException e) {
				e.printStackTrace();
			}
			// Caso comprador
			if (mr.getRol().equals("buyer") && !buyers.contains(request.getSender())) {
				buyers.add(request.getSender());
				ACLMessage msg = request.createReply();
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Caso vendedor
			else if (mr.getRol().equals("seller") && !sellers.contains(request.getSender())) {
				sellers.add(request.getSender());
				ACLMessage msg = request.createReply();
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Registro no v·lido
			else {
				ACLMessage msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				return msg;
			}
		}

		@Override
		protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
			return response;
		}
	}

	private class Protocolo_deposito_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;

		public Protocolo_deposito_respuesta(Agent a, MessageTemplate mt) {
			super(a);
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {// aumentar condiciones
				getLogger().info("Protocolo_deposito_respuesta", "Lotes recibidos!");
				// hacer cosas

			}
		}
	}
}
