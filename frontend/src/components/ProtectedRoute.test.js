import { render, screen } from '@testing-library/react';
import { ProtectedRoute, PublicOnlyRoute } from './ProtectedRoute';

let mockStatus = 'loading';

jest.mock('react-router-dom', () => ({
  Navigate: ({ to }) => <div data-testid="redirect">{to}</div>,
  Outlet: () => <div>private content</div>,
}), { virtual: true });
jest.mock('../context/AuthContext', () => ({ useAuth: () => ({ status: mockStatus }) }));

test.each([
  ['loading', null, 'status'],
  ['anonymous', '/login', 'redirect'],
  ['authenticated', null, 'content'],
])('ProtectedRoute while %s', (status, target, kind) => {
  mockStatus = status;
  render(<ProtectedRoute />);
  if (kind === 'redirect') expect(screen.getByTestId('redirect')).toHaveTextContent(target);
  if (kind === 'content') expect(screen.getByText('private content')).toBeInTheDocument();
  if (kind === 'status') expect(screen.getByRole('status')).toBeInTheDocument();
});

test('PublicOnlyRoute sends authenticated users to the dashboard', () => {
  mockStatus = 'authenticated';
  render(<PublicOnlyRoute />);
  expect(screen.getByTestId('redirect')).toHaveTextContent('/dashboard');
});

test('PublicOnlyRoute shows the page to anonymous users', () => {
  mockStatus = 'anonymous';
  render(<PublicOnlyRoute />);
  expect(screen.getByText('private content')).toBeInTheDocument();
});
