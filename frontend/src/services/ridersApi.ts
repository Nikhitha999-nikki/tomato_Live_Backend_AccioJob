import { api } from '../lib/api'
import type { LocationRequest, RiderOffer } from '../types/api'

export async function updateLocation(riderId: string, payload: LocationRequest) {
  const response = await api.post(`/riders/${riderId}/location`, payload)
  return response.data
}

export async function getOffers(riderId: string) {
  const response = await api.get<{ offers: RiderOffer[] }>(`/riders/${riderId}/offers`)
  return response.data.offers
}

export async function acceptOffer(riderId: string, offerId: string) {
  const response = await api.post(`/riders/${riderId}/offers/${offerId}/accept`)
  return response.data
}
