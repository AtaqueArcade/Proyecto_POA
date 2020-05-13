package es.um.poa.agents.fishmarket;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import org.yaml.snakeyaml.Yaml;
import jade.domain.FIPAException;
import es.um.poa.agents.POAAgent;
import es.um.poa.agents.seller.Lot;
import es.um.poa.messages.MensajeCompra;
import es.um.poa.messages.MensajeCredito;
import es.um.poa.messages.MensajeLotes;
import es.um.poa.messages.MensajePago;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.messages.MensajeSubasta;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.domain.FIPAAgentManagement.RefuseException;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREResponder;

/**
 * Clase que representa el agente de la Lonja
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class FishMarketAgent extends POAAgent {

	// -------------
	// Atributos
	// -------------

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Conjunto de vendedores registrados en la lonja
	 */
	private Set<AID> sellers;

	/**
	 * Conjunto de compradores registrados en la lonja
	 */
	private Set<AID> buyers;

	/**
	 * Lista de Lotes que tiene la lonja de cada vendedor para ser subastados
	 */
	private Map<AID, List<Lot>> lotes;

	/**
	 * Lista de Lotes comprados por algun agente comprador en la subasta
	 */
	private Map<AID, List<Lot>> lotesComprados;

	/**
	 * Ingresos que tiene cada agente vendedor
	 */
	private Map<AID, Double> ingresosSeller;

	/**
	 * Mapa para saber que agentes vendedores han sido notificados a la hora de
	 * recibir un pago
	 */
	private Map<AID, Boolean> notificacionesSeller;

	/**
	 * Credito que tiene a disposicion cada agente comprador
	 */
	private Map<AID, Double> creditoBuyer;

	/**
	 * Cantidad de dinero que es disminuido en cada interaccion del protocolo
	 * subasta
	 */
	private double decaidaDePrecio;

	/**
	 * Frecuencia con la que el precio de un lote va disminuyendo en la subasta
	 */
	private int ratioDecaida;

	/**
	 * Comision que se lleva la lonja tras una venta
	 */
	private double comisionLonja;

	/**
	 * Cantidad de dinero que se ha llevado la lonja como beneficio de la subasta
	 */
	private double beneficioLonja;

	/**
	 * Precio minimo que podría tener un lote en la subasta, si disminuye por debajo
	 * de este precio el lote es descartado
	 */
	private double precioMinimo;

	/**
	 * Precio inicial que tendrá un lote en la subasta
	 */
	private double precioInicial;

	/**
	 * En esta funcion se inicializa el agente y se añaden todos sus comportamientos
	 */
	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			FishMarketAgentConfig config = initAgentFromConfigFile(configFile);

			if (config != null) {
				this.sellers = new HashSet<AID>();
				this.buyers = new HashSet<AID>();
				this.lotes = new HashMap<AID, List<Lot>>();
				this.lotesComprados = new HashMap<AID, List<Lot>>();
				this.ingresosSeller = new HashMap<AID, Double>();
				this.notificacionesSeller = new HashMap<AID, Boolean>();
				this.creditoBuyer = new HashMap<AID, Double>();
				this.precioMinimo = config.getPrecioMinimo();
				this.precioInicial = config.getPrecioInicial();
				this.decaidaDePrecio = config.getDecaidaDePrecio();
				this.ratioDecaida = config.getRatioDecaida();
				this.comisionLonja = config.getComisionLonja(); // Establecido
																// al 10%
				this.beneficioLonja = 0.0;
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

				// Ingresar dinero de los vendedores
				template = MessageTemplate.MatchConversationId(Tokens.INGRESO);
				addBehaviour(new Protocolo_cobro(this, 6000, template));

				// Ingresar dinero en las cuentas de los compradores
				template = MessageTemplate.MatchConversationId(Tokens.CREDITO);
				addBehaviour(new Protocolo_apertura_credito_respuesta(template));

				// Procesar las compras de los compradores
				template = MessageTemplate.MatchConversationId(Tokens.COMPRAS);
				addBehaviour(new Protocolo_retirada_compras_respuesta(template));

				// Comportamiento de la subasta
				template = MessageTemplate.MatchConversationId(Tokens.SUBASTA);
				addBehaviour(new Protocolo_subasta(precioMinimo, precioInicial, template));

			}
		} else {
			this.getLogger().info("ERROR", "Requiere fichero de cofiguracion.");
			doDelete();
		}
	}

	/**
	 * @param fileName Archivo que contiene la configuración del agente
	 * @return Configuracion tras ser parseada
	 */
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

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de registrar
	 * a los agentes vendedor y comprador en su mercado
	 */
	private class Protocolo_registro_respuesta extends AchieveREResponder {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Creamos un mensaje de tipo registro
		 */
		MensajeRegistro mr;

		/**
		 * @param a  Agente que manda el mensaje
		 * @param mt Plantilla que sigue el mensaje de respuesta que sera enviado
		 */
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
			ACLMessage msg = request.createReply();
			// Caso comprador
			if (mr.getRol().equals("buyer") && !buyers.contains(request.getSender())) {
				buyers.add(request.getSender());
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Caso vendedor
			else if (mr.getRol().equals("seller") && !sellers.contains(request.getSender())) {
				sellers.add(request.getSender());
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Registro no válido
			else {
				msg.setPerformative(ACLMessage.REFUSE);
				return msg;
			}
		}

		@Override
		protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
			return response;
		}
	}

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de contestar
	 * a un vendedor tras este depositarle sus lotes
	 */
	private class Protocolo_deposito_respuesta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que forma el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param a  Agente que manda el mensaje
		 * @param mt Plantilla que sigue el mensaje de respuesta que sera enviado
		 */
		public Protocolo_deposito_respuesta(Agent a, MessageTemplate mt) {
			super(a);
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null && request.getPerformative() == ACLMessage.REQUEST) {
				msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				if (sellers.contains(request.getSender())) {
					MensajeLotes ml = null;
					try {
						ml = (MensajeLotes) request.getContentObject();
					} catch (UnreadableException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					ml.getLotes();
					synchronized (lotes) {
						if (lotes.get(request.getSender()) == null) {
							lotes.put(request.getSender(), new LinkedList<Lot>());
						}
						lotes.get(request.getSender()).addAll(ml.getLotes());
					}
					msg.setPerformative(ACLMessage.AGREE);
					getLogger().info("Protocolo_deposito_respuesta", "El vendedor " + request.getSender().getName()
							+ " ha agregado " + ml.getLotes().toString() + " a la lonja");
				}
				myAgent.send(msg);
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de pagar a
	 * los vendedores los lotes que se han subastado con exito
	 */
	private class Protocolo_cobro extends TickerBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Conjunto de vendedores que han rechazado el cobro
		 */
		private Set<AID> sellers_to_avoid = new HashSet<AID>();

		/**
		 * Plantilla que forma el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param a      Agente que manda el mensaje
		 * @param period Frecuencia con la que el comportamiento es ejecutado
		 * @param mt     Plantilla que sigue el mensaje que sera enviado
		 */
		public Protocolo_cobro(Agent a, long period, MessageTemplate mt) {
			super(a, period);
			this.mt = mt;
		}

		@Override
		public void onTick() {
			msg = new ACLMessage(ACLMessage.INFORM);
			for (AID seller : sellers) {
				synchronized (ingresosSeller) {
					boolean notificado = true;
					if (notificacionesSeller.get(seller) == null)
						notificado = false;
					else if (!notificacionesSeller.get(seller))
						notificado = false;
					if ((ingresosSeller.get(seller) != null) && (ingresosSeller.get(seller) > 0)
							&& !sellers_to_avoid.contains(seller) && !notificado) {
						msg = new ACLMessage(ACLMessage.INFORM);
						msg.addReceiver(seller);
						msg.setConversationId(Tokens.INGRESO);
						myAgent.send(msg);
						notificacionesSeller.put(seller, true);
					}
				}
			}
			// Dos formas de procesar el pago: que confirme la transacción en el
			// momento o que el vendedor la deniegue para requerirla
			// él con sus parámetros
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {
				// Deniega el pago, enviará el mensaje cuando considere
				if (request.getPerformative() == ACLMessage.REFUSE)
					sellers_to_avoid.add(request.getSender());
				// Acepta todos los pagos, automatizados y del vendedor
				else if (request.getPerformative() == ACLMessage.AGREE) {
					if ((ingresosSeller.get(request.getSender()) != null)
							&& (ingresosSeller.get(request.getSender()) > 0)) {
						ACLMessage payment = new ACLMessage(ACLMessage.CONFIRM);
						payment.addReceiver(request.getSender());
						payment.setConversationId(Tokens.INGRESO);
						MensajePago mp = new MensajePago();
						mp.setCantidad(ingresosSeller.get(request.getSender()));
						try {
							payment.setContentObject(mp);
						} catch (IOException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
						myAgent.send(payment);
						synchronized (ingresosSeller) {
							ingresosSeller.put(request.getSender(), 0.0);
							notificacionesSeller.put(request.getSender(), true);
						}
					} else {
						ACLMessage wrongPayment = new ACLMessage(ACLMessage.FAILURE);
						wrongPayment.addReceiver(request.getSender());
						wrongPayment.setConversationId(Tokens.INGRESO);
						myAgent.send(wrongPayment);
					}
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de controlar
	 * la apertura de una linea de credito por parte de un agente comprador
	 */
	private class Protocolo_apertura_credito_respuesta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que forma el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param mt Plantilla que serguirá el mensaje que se envie como respuesta
		 */
		public Protocolo_apertura_credito_respuesta(MessageTemplate mt) {
			this.mt = mt;
		}

		@Override
		public void action() {
			msg = myAgent.receive(mt);
			if (msg != null) {
				if ((msg.getPerformative() == ACLMessage.REQUEST) && buyers.contains(msg.getSender())) {
					try {
						MensajeCredito mc = (MensajeCredito) msg.getContentObject();
						creditoBuyer.put(msg.getSender(), mc.getCredito());
						getLogger().info("Protocolo_apertura_credito_respuesta",
								"Agente comprador " + msg.getSender().getName() + " ha añadido fondos ("
										+ mc.getCredito() + "€) a su cartera");
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de dar a los
	 * agentes compradores los distintos lotes que han ganado pujando en la subasta
	 */
	private class Protocolo_retirada_compras_respuesta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que forma el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param mt Plantilla que serguirá el mensaje que se envie como respuesta
		 */
		public Protocolo_retirada_compras_respuesta(MessageTemplate mt) {
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {
				msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				synchronized (lotesComprados) {
					if ((request.getPerformative() == ACLMessage.REQUEST) && (buyers.contains(request.getSender()))
							&& lotesComprados.containsKey(request.getSender())
							&& (lotesComprados.get(request.getSender()).size() > 0)) {
						msg.setPerformative(ACLMessage.AGREE);
						MensajeCompra mc = new MensajeCompra();
						mc.setLotes(lotesComprados.get(request.getSender()));
						lotesComprados.put(request.getSender(), new LinkedList<Lot>());

						try {
							msg.setContentObject(mc);
						} catch (IOException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}
				}
				myAgent.send(msg);
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente lonja a la hora de subastar
	 * los lotes que tiene a disposicion
	 */
	private class Protocolo_subasta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que forma el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * AID del Agente Vendedor que esta vendiendo uno de sus lotes en la subasta
		 */
		private AID vendedorMercancia;

		/**
		 * AID del Agente Comprador que ha ganado la puja de un lote
		 */
		private AID compradorMercancia;

		/**
		 * Precio minimo que tendra la subasta de un lote, si disminuye de ese precio el
		 * lote sera descartado
		 */
		private double precioMinimo;

		/**
		 * Precio inicial que tendra el lote al iniciar una subasta
		 */
		private double precioInicial;

		/**
		 * Precio que tiene el lote en el momento en el que se esta subastando
		 */
		private double precioActual;

		/**
		 * @param precioMinimo  Precio minimo que tendra la subasta de un lote, si
		 *                      disminuye de ese precio el lote sera descartado
		 * @param precioInicial Precio inicial que tendra el lote al iniciar una subasta
		 * @param mt            Plantilla que seguiran los mensajes que seran enviados
		 */
		public Protocolo_subasta(double precioMinimo, double precioInicial, MessageTemplate mt) {
			this.mt = mt;
			this.precioMinimo = precioMinimo;
			this.precioInicial = precioInicial;
		}

		@Override
		public void action() {
			synchronized (lotes) {
				// Todos los lotes se pondrán a subasta, uno tras otro
				Set<Map.Entry<AID, List<Lot>>> entrySet = lotes.entrySet();
				Iterator<Entry<AID, List<Lot>>> iterator = entrySet.iterator();
				while (iterator.hasNext()) {
					Entry<AID, List<Lot>> entry = iterator.next();
					vendedorMercancia = entry.getKey();
					List<Lot> lotesASubastar = entry.getValue();
					synchronized (lotesASubastar) {
						for (Lot mercanciaSubastada : lotesASubastar) {
							precioActual = precioInicial + decaidaDePrecio;
							ACLMessage request = myAgent.receive(mt);
							while ((request == null) && precioActual >= precioMinimo + decaidaDePrecio) {
								precioActual -= decaidaDePrecio;
								getLogger().info("Protocolo_subasta", "Ofertandose el lote "
										+ mercanciaSubastada.toString() + " en la lonja por " + precioActual + "€");
								MensajeSubasta ms = new MensajeSubasta();
								ms.setLote(mercanciaSubastada);
								ms.setPrecio(precioActual);
								msg = new ACLMessage(ACLMessage.INFORM);
								msg.setConversationId(Tokens.SUBASTA);
								try {
									msg.setContentObject(ms);
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
								}
								for (AID buyer : buyers) {
									if ((creditoBuyer.get(buyer) != null)
											&& (creditoBuyer.get(buyer) >= precioActual)) {
										msg.addReceiver(buyer);
										myAgent.send(msg);
									}
								}
								try {
									Thread.sleep(ratioDecaida);
								} catch (InterruptedException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
								}
								request = myAgent.receive(mt);
							}
							// El mensaje de alguien interesado ha llegado,
							// actualizamos todas las partes implicadas en la
							// compra
							if (precioActual >= precioMinimo + decaidaDePrecio) {
								compradorMercancia = request.getSender();
								synchronized (creditoBuyer) {
									creditoBuyer.put(compradorMercancia,
											creditoBuyer.get(compradorMercancia) - precioActual);
								}
								synchronized (ingresosSeller) {
									if (ingresosSeller.get(vendedorMercancia) != null) {
										ingresosSeller.put(vendedorMercancia, ingresosSeller.get(vendedorMercancia)
												+ (precioActual * (1 - comisionLonja)));
									} else
										ingresosSeller.put(vendedorMercancia, (precioActual * (1 - comisionLonja)));
									beneficioLonja += (precioActual * comisionLonja);
									getLogger().info("Protocolo_subasta",
											"Lote " + mercanciaSubastada.toString() + " comprado por "
													+ request.getSender().getName().toString() + " a " + precioActual
													+ "€!\n" + "La lonja lleva un beneficio acumulado de "
													+ beneficioLonja + "€");
									synchronized (lotesComprados) {
										if (lotesComprados.get(compradorMercancia) == null)
											lotesComprados.put(compradorMercancia, new LinkedList<Lot>());
										lotesComprados.get(compradorMercancia).add(mercanciaSubastada);
									}
									// Informar a los fallidos
									request = myAgent.receive(mt);
									while (request != null) {
										if (compradorMercancia != request.getSender()) {
											ACLMessage rechazar = request.createReply();
											rechazar.setPerformative(ACLMessage.REFUSE);
											myAgent.send(rechazar);
											request = myAgent.receive(mt);
										}
									}
								}
							}
							// El lote subastado ha pasado su precio minimo
							else {
								getLogger().info("Protocolo_subasta", "Nadie ha comprado el lote "
										+ mercanciaSubastada.toString() + ", mercancia descartada");
								ACLMessage loteDescartado = new ACLMessage(ACLMessage.INFORM);
								loteDescartado.addReceiver(vendedorMercancia);
								loteDescartado.setConversationId(Tokens.SUBASTA);
								// TODO Enviar en un mensaje el lote descartado
								// a su vendedor para "devolverselo"?
								myAgent.send(loteDescartado);
							}
						}
					}
					// Los lotes del vendedor han sido vendidos
					lotes.remove(vendedorMercancia);
				}
			}
		}
	}
}
