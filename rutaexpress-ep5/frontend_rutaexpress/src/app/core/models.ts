/** Contratos JSON del BFF (bff_rutaexpress). */

export interface Shipment {
  id: number;
  trackingNumber: string;
  senderEmail: string;
  recipientAddress: string;
  status: string;
  weightKg: number;
  createdAt: string | null;
}

export interface CreateShipment {
  senderEmail: string;
  recipientAddress: string;
  weightKg: number;
}

export interface CatalogItem {
  id: number;
  serviceName: string;
  description: string | null;
  basePrice: number;
  availableCapacity: number;
  active: boolean;
}

export interface CreateCatalogItem {
  serviceName: string;
  description: string;
  basePrice: number;
  availableCapacity: number;
}

/** Resumen calculado por analytics a partir de los eventos Kafka. */
export interface AnalyticsSummary {
  shipmentEventsProcessed: number;
  shipmentsCreated: number;
  statusChangesByStatus: Record<string, number>;
  catalogItemsRegistered: number;
  averageBasePrice: number;
  totalAvailableCapacity: number;
}
